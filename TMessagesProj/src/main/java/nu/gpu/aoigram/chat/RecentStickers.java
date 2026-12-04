package nu.gpu.aoigram.chat;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.text.SpannableString;
import android.text.Spanned;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.DefaultItemAnimator;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeBind;
import org.telegram.ui.Cells.StickerEmojiCell;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.ColoredImageSpan;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.Components.SizeNotifierFrameLayout;
import org.telegram.ui.Dictation.DictationController;
import org.telegram.ui.Gifts.GiftMarketMorphMenu;

import java.util.ArrayList;
import java.util.function.Consumer;

import nu.gpu.aoigram.config.AoiConfig;

public final class RecentStickers {

    public static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 100;
    private static final int STEP = 20;
    public static final TLRPC.Document MORE_ITEM = new TLRPC.TL_documentEmpty();
    public static final Object PAYLOAD = new Object();

    private RecentStickers() {
    }

    public static int limit() {
        return AoiConfig.recentStickersLimit.get();
    }

    public static boolean stepUp() {
        int current = limit();
        if (current >= MAX_LIMIT) {
            return false;
        }
        AoiConfig.recentStickersLimit.set(current + STEP);
        return true;
    }

    public static ArrayList<TLRPC.Document> load(int currentAccount) {
        MediaDataController mediaDataController = MediaDataController.getInstance(currentAccount);
        ArrayList<TLRPC.Document> raw = mediaDataController.getRecentStickersNoCopy(MediaDataController.TYPE_IMAGE);
        boolean blockPremium = MessagesController.getInstance(currentAccount).premiumFeaturesBlocked();
        ArrayList<TLRPC.Document> result = new ArrayList<>();
        for (int i = 0; i < raw.size() && result.size() < MAX_LIMIT; i++) {
            TLRPC.Document doc = raw.get(i);
            if (blockPremium && MessageObject.isPremiumSticker(doc) || mediaDataController.isStickerInFavorites(doc)) {
                continue;
            }
            result.add(doc);
        }
        return result;
    }

    public static int shown(int total, int columns, boolean hasCreate) {
        int createSlots = hasCreate ? 1 : 0;
        int fill = (int) Math.ceil((createSlots + limit() + 1) / (float) columns) * columns - createSlots - 1;
        return total > fill + 1 ? fill : total;
    }

    public static ArrayList<TLRPC.Document> cells(ArrayList<TLRPC.Document> recent, int shown, boolean hasCreate) {
        ArrayList<TLRPC.Document> cells = new ArrayList<>(recent.subList(0, shown));
        if (hasCreate && !cells.isEmpty()) {
            cells.add(0, new TLRPC.TL_documentEmpty());
        }
        if (shown < recent.size()) {
            cells.add(MORE_ITEM);
        }
        return cells;
    }

    public static CharSequence badgeText(int limit) {
        SpannableString text = new SpannableString(limit + "v");
        ColoredImageSpan arrow = new ColoredImageSpan(R.drawable.arrow_more, ColoredImageSpan.ALIGN_CENTER);
        arrow.setSize(dp(12));
        arrow.translate(0, dp(.5f));
        text.setSpan(arrow, text.length() - 1, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return text;
    }

    public static DefaultItemAnimator createItemAnimator() {
        DefaultItemAnimator animator = new DefaultItemAnimator() {
            @Override
            protected float animateByScale(View view) {
                return view instanceof StickerEmojiCell || view instanceof MoreCell ? 0.5f : 0f;
            }
        };
        animator.setDelayAnimations(false);
        animator.setAddDelay(0);
        animator.setMoveDelay(0);
        animator.setDelayIncrement(12);
        animator.setAddDuration(220);
        animator.setMoveDuration(250);
        animator.setRemoveDuration(180);
        animator.setChangeDuration(180);
        animator.setInterpolator(CubicBezierInterpolator.EASE_OUT_QUINT);
        return animator;
    }

    public static GiftMarketMorphMenu showLimitMenu(
            BaseFragment fragment,
            ViewGroup emojiView,
            View stickersGridView,
            View anchor,
            Theme.ResourcesProvider resourcesProvider,
            boolean glassDesign,
            Runnable onLimitChanged
    ) {
        anchor.animate().setListener(null).cancel();
        anchor.setTranslationX(0f);
        ViewGroup overlay = fragment != null && fragment.getParentLayout() != null ? fragment.getParentLayout().getOverlayContainerView() : null;
        WindowInsetsCompat insets = overlay != null ? ViewCompat.getRootWindowInsets(overlay) : null;
        boolean inFragmentWindow = insets != null && overlay.getWindowToken() == anchor.getWindowToken();
        ViewGroup container = inFragmentWindow ? overlay : emojiView;
        View previousFocus = anchor.getRootView().findFocus();
        int current = limit();
        int[] menuLoc = new int[2];
        int[] childLoc = new int[2];
        Paint panelBgPaint = new Paint();
        panelBgPaint.setColor(Theme.getColor(glassDesign && !inFragmentWindow ? Theme.key_dialogBackground : Theme.key_chat_emojiPanelBackground, resourcesProvider));

        GiftMarketMorphMenu menu = new GiftMarketMorphMenu(anchor.getContext(), anchor, resourcesProvider, c -> {
            container.getLocationInWindow(menuLoc);
            if (inFragmentWindow) {
                View fragmentView = fragment.getFragmentView();
                if (fragmentView instanceof SizeNotifierFrameLayout layout) {
                    Drawable bg = layout.getBackgroundImage();
                    if (bg != null) {
                        layout.getLocationInWindow(childLoc);
                        c.save();
                        c.translate(childLoc[0] - menuLoc[0], childLoc[1] - menuLoc[1]);
                        bg.draw(c);
                        c.restore();
                    }
                }
                if (fragment instanceof ChatActivity chat) {
                    View chatList = chat.getChatListView();
                    if (chatList != null && chatList.getVisibility() == View.VISIBLE && chatList.getWidth() > 0) {
                        chatList.getLocationInWindow(childLoc);
                        c.save();
                        c.translate(childLoc[0] - menuLoc[0], childLoc[1] - menuLoc[1]);
                        chatList.draw(c);
                        c.restore();
                    }
                }
                if (emojiView.getVisibility() == View.VISIBLE && emojiView.getWidth() > 0) {
                    emojiView.getLocationInWindow(childLoc);
                    float left = childLoc[0] - menuLoc[0];
                    float top = childLoc[1] - menuLoc[1];
                    c.drawRect(left, top, left + emojiView.getWidth(), top + emojiView.getHeight(), panelBgPaint);
                }
            } else {
                Drawable bg = emojiView.getBackground();
                if (bg != null) {
                    bg.draw(c);
                } else {
                    c.drawRect(0, 0, emojiView.getWidth(), emojiView.getHeight(), panelBgPaint);
                }
            }
            if (stickersGridView.getVisibility() == View.VISIBLE && stickersGridView.getWidth() > 0) {
                stickersGridView.getLocationInWindow(childLoc);
                c.save();
                c.translate(childLoc[0] - menuLoc[0], childLoc[1] - menuLoc[1]);
                stickersGridView.draw(c);
                c.restore();
            }
        }) {
            private Runnable unregisterBack;

            @SuppressWarnings("DataFlowIssue")
            @Override
            protected void onAttachedToWindow() {
                super.onAttachedToWindow();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    OnBackInvokedDispatcher dispatcher = findOnBackInvokedDispatcher();
                    OnBackInvokedCallback callback = () -> close(null);
                    dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_OVERLAY, callback);
                    unregisterBack = () -> dispatcher.unregisterOnBackInvokedCallback(callback);
                }
            }

            @Override
            protected void onDetachedFromWindow() {
                super.onDetachedFromWindow();
                if (unregisterBack != null) {
                    unregisterBack.run();
                }
            }

            @Override
            public boolean dispatchTouchEvent(MotionEvent ev) {
                if (ev.getActionMasked() == MotionEvent.ACTION_CANCEL) {
                    close(null);
                }
                return super.dispatchTouchEvent(ev);
            }
        };
        menu.setMinWidth(152).setKeepAnchorBackground(true);
        int textColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider);
        for (int limit = DEFAULT_LIMIT; limit <= MAX_LIMIT; limit += STEP) {
            int value = limit;
            menu.addRow(DictationController.makeCheckRow(anchor.getContext(), String.valueOf(value), textColor, value == current), 44, () -> {
                if (value == current) {
                    return;
                }
                AoiConfig.recentStickersLimit.set(value);
                if (value > DEFAULT_LIMIT) {
                    ((TextView) anchor).setText(badgeText(value));
                }
            });
        }
        menu.setOnClosed(() -> {
            if (previousFocus != null) {
                previousFocus.requestFocus();
            }
            if (limit() != current) {
                onLimitChanged.run();
            }
        });
        menu.setFocusableInTouchMode(true);
        menu.setOnKeyListener((v, keyCode, event) -> {
            if (keyCode != KeyEvent.KEYCODE_BACK) return false;
            if (event.getAction() == KeyEvent.ACTION_UP) menu.close(null);
            return true;
        });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        if (inFragmentWindow) {
            lp.bottomMargin = AndroidUtilities.getDefaultWindowInsets(insets, false).bottom;
        }
        container.addView(menu, lp);
        menu.requestFocus();
        menu.open();
        return menu;
    }

    @SuppressLint({"ViewConstructor", "SetTextI18n"})
    public static final class MoreCell extends FrameLayout {

        private final TextView countView;

        public MoreCell(Context context, Theme.ResourcesProvider resourcesProvider, Consumer<View> onExpand) {
            super(context);

            LinearLayout containerLayout = new LinearLayout(context);
            containerLayout.setOrientation(LinearLayout.VERTICAL);
            containerLayout.setGravity(Gravity.CENTER);
            ThemeBind.fillBackground(
                    containerLayout,
                    Theme.createRoundRectDrawable(dp(13), Theme.multAlpha(Theme.getColor(Theme.key_chat_emojiPanelIcon, resourcesProvider), .12f)),
                    ThemeBind.multAlpha(Theme.key_chat_emojiPanelIcon, .12f),
                    resourcesProvider
            );
            ScaleStateListAnimator.apply(containerLayout, .1f, 1.5f);
            containerLayout.setOnClickListener(v -> onExpand.accept(this));

            countView = new TextView(context);
            countView.setGravity(Gravity.CENTER);
            countView.setSingleLine(true);
            ThemeBind.textColor(countView, Theme.key_chat_emojiPanelIcon, resourcesProvider);
            countView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
            countView.setTypeface(AndroidUtilities.bold());
            containerLayout.addView(countView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER));

            TextView labelView = new TextView(context);
            labelView.setGravity(Gravity.CENTER);
            labelView.setSingleLine(true);
            ThemeBind.textColor(labelView, Theme.key_chat_emojiPanelIcon, resourcesProvider);
            labelView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
            labelView.setTypeface(AndroidUtilities.bold());
            labelView.setText(getString(R.string.RecentStickersMore));
            containerLayout.addView(labelView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER, 0, 2, 0, 0));

            addView(containerLayout, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.FILL, 8, 8, 8, 8));
        }

        public void setCount(int remaining) {
            countView.setText("+" + remaining);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(dp(82), MeasureSpec.EXACTLY));
        }
    }
}
