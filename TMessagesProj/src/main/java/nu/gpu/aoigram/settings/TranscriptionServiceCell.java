package nu.gpu.aoigram.settings;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.PorterDuff;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RadioButton;

final class TranscriptionServiceCell extends FrameLayout {

    final LinearLayout name;
    private final TextView text;
    private final RadioButton radio;

    TranscriptionServiceCell(Context context, Runnable onName, Runnable onSelect) {
        super(context);
        boolean rtl = LocaleController.isRTL;

        text = new TextView(context);
        ThemeBind.textColor(text, Theme.key_windowBackgroundWhiteBlackText);
        text.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        text.setSingleLine(true);
        text.setEllipsize(TextUtils.TruncateAt.END);
        ImageView arrow = new ImageView(context);
        arrow.setImageResource(R.drawable.arrow_more);
        ThemeBind.colorFilter(arrow, Theme.key_windowBackgroundWhiteBlackText, PorterDuff.Mode.MULTIPLY);
        name = new LinearLayout(context);
        name.setGravity(Gravity.CENTER_VERTICAL);
        name.setPadding(dp(6), 0, dp(6), 0);
        if (rtl) name.addView(arrow, LayoutHelper.createLinear(16, 16, Gravity.CENTER_VERTICAL, 0, 0, 3, 0));
        name.addView(text, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));
        if (!rtl) name.addView(arrow, LayoutHelper.createLinear(16, 16, Gravity.CENTER_VERTICAL, 3, 0, 0, 0));
        name.setOnClickListener(v -> onName.run());
        addView(name, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, 34, (rtl ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL, rtl ? 61 : 15, 0, rtl ? 15 : 61, 0));

        radio = new RadioButton(context);
        radio.setSize(dp(20));
        ThemeBind.radioColors(radio, Theme.key_radioBackground, Theme.key_radioBackgroundChecked);
        addView(radio, LayoutHelper.createFrame(22, 22, (rtl ? Gravity.LEFT : Gravity.RIGHT) | Gravity.TOP, 20, 15, 20, 0));

        setBackground(Theme.getSelectorDrawable(false));
        setOnClickListener(v -> onSelect.run());
    }

    void set(CharSequence label, boolean checked) {
        text.setText(label);
        radio.setChecked(checked, isAttachedToWindow());
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(dp(50), MeasureSpec.EXACTLY));
    }
}
