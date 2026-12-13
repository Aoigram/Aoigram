package nu.gpu.aoigram.translate;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.PorterDuff;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.inputmethod.EditorInfo;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.utils.TextWatcherImpl;
import org.telegram.ui.ActionBar.ActionBarMenuSubItem;
import org.telegram.ui.ActionBar.ActionBarPopupWindow.ActionBarPopupWindowLayout;
import org.telegram.ui.ActionBar.ActionBarPopupWindow.GapView;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.PopupSwipeBackLayout;
import org.telegram.ui.Components.blur3.BlurredBackgroundDrawableViewFactory;
import org.telegram.ui.Components.blur3.drawable.color.impl.BlurredBackgroundProviderImpl;

import java.util.Locale;

import nu.gpu.aoigram.translate.llm.LlmSettings;

public final class TranslationMenu {

    @SuppressWarnings("DataFlowIssue")
    public static void bind(ChatManualTranslation session, BaseFragment fragment, ActionBarPopupWindowLayout popup, ActionBarMenuSubItem item, MessageObject selected, MessageObject.GroupedMessages group, BlurredBackgroundDrawableViewFactory backgroundFactory, Runnable requestIme, Runnable close) {
        MessageObject caption = group == null ? null : group.findCaptionMessageObject();
        MessageObject message = caption == null ? selected : caption;
        var controller = MessagesController.getInstance(fragment.getCurrentAccount()).getTranslateController();
        if (!message.isOutOwner() && controller.isTranslatingDialog(message.getDialogId()) || !message.translated && !controller.isContextTranslateEnabled()) {
            item.setVisibility(View.GONE);
            return;
        }
        item.setText(getString(message.translated ? R.string.TranslationShowOriginal : R.string.TranslateMessage));
        item.setOnClickListener(view -> {
            close.run();
            if (message.translated) {
                session.showOriginal(message);
            } else {
                session.translateDefault(fragment, message);
            }
        });
        if (message.translated) return;
        item.setOnLongClickListener(view -> {
            int index = addPage(popup, languagePage(session, fragment, popup, message, backgroundFactory, requestIme, close));
            item.setOnLongClickListener(v -> {
                popup.getSwipeBack().openForeground(index);
                return true;
            });
            popup.getSwipeBack().openForeground(index);
            return true;
        });
        setupRightButton(item, fragment.getResourceProvider(), R.string.TranslationProvider);
        item.getRightIcon().setOnClickListener(view -> {
            ActionBarPopupWindowLayout menu = page(fragment, popup, backgroundFactory, 0);
            ActionBarMenuSubItem providerItem = action(fragment, menu, getString(R.string.TranslationProvider), null);
            providerItem.setRightIcon(R.drawable.msg_arrowright);
            providerItem.setOnClickListener(v -> {
                ActionBarPopupWindowLayout providers = page(fragment, menu, backgroundFactory, 0);
                for (int i = 0; i < TranslationOptions.NAMES.length; i++) {
                    if (i == TranslationOptions.LLM) continue;
                    int provider = i;
                    action(fragment, providers, TranslationOptions.NAMES[i], () -> {
                        close.run();
                        session.translate(fragment, message, new TranslationOptions(provider, TranslationOptions.defaultLanguage()));
                    });
                }
                int index = addPage(menu, providers);
                providerItem.setOnClickListener(v1 -> menu.getSwipeBack().openForeground(index));
                menu.getSwipeBack().openForeground(index);
            });
            ActionBarMenuSubItem languageItem = action(fragment, menu, getString(R.string.TranslationLanguage), null);
            languageItem.setRightIcon(R.drawable.msg_arrowright);
            languageItem.setOnClickListener(v -> {
                int index = addPage(menu, languagePage(session, fragment, menu, message, backgroundFactory, requestIme, close));
                languageItem.setOnClickListener(v1 -> menu.getSwipeBack().openForeground(index));
                menu.getSwipeBack().openForeground(index);
            });
            if (new LlmSettings().isConfigured()) {
                action(fragment, menu, getString(R.string.TranslateWithAI), () -> {
                    close.run();
                    session.translate(fragment, message, new TranslationOptions(TranslationOptions.LLM, TranslationOptions.defaultLanguage()));
                });
            }
            int index = addPage(popup, menu);
            item.getRightIcon().setOnClickListener(v -> popup.getSwipeBack().openForeground(index));
            popup.getSwipeBack().openForeground(index);
        });
    }

    static void setupRightButton(ActionBarMenuSubItem item, Theme.ResourcesProvider resourcesProvider, int description) {
        item.setRightIcon(R.drawable.msg_arrowright);
        item.setPadding(dp(LocaleController.isRTL ? 0 : 18), 0, dp(LocaleController.isRTL ? 18 : 0), 0);
        item.getRightIcon().getLayoutParams().width = dp(40);
        int selector = Theme.getColor(Theme.key_dialogButtonSelector, resourcesProvider);
        item.getRightIcon().setBackground(LocaleController.isRTL
                ? Theme.createRadSelectorDrawable(selector, 0, 6, 6, 0)
                : Theme.createRadSelectorDrawable(selector, 6, 0, 0, 6));
        item.getRightIcon().setContentDescription(getString(description));
    }

    private static ActionBarPopupWindowLayout languagePage(ChatManualTranslation session, BaseFragment fragment, ActionBarPopupWindowLayout parent, MessageObject message, BlurredBackgroundDrawableViewFactory backgroundFactory, Runnable requestIme, Runnable close) {
        ActionBarPopupWindowLayout languages = page(fragment, parent, backgroundFactory, ActionBarPopupWindowLayout.FLAG_DONT_USE_SCROLLVIEW);
        Context context = fragment.getContext();
        int textColor = Theme.getColor(Theme.key_actionBarDefaultSubmenuItem, fragment.getResourceProvider());
        int hintColor = Theme.multAlpha(textColor, .45f);
        FrameLayout searchRow = new FrameLayout(context);
        ImageView searchIcon = new ImageView(context);
        searchIcon.setImageResource(R.drawable.msg_search);
        searchIcon.setColorFilter(hintColor, PorterDuff.Mode.SRC_IN);
        searchRow.addView(searchIcon, LayoutHelper.createFrameRelatively(24, 24, Gravity.START | Gravity.CENTER_VERTICAL, 18, 0, 0, 0));
        EditTextBoldCursor search = new EditTextBoldCursor(context) {
            @Override
            public boolean dispatchTouchEvent(MotionEvent event) {
                if (event.getAction() == MotionEvent.ACTION_DOWN) requestIme.run();
                return super.dispatchTouchEvent(event);
            }

            @Override
            public boolean performAccessibilityAction(int action, Bundle arguments) {
                if (action == AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS) requestIme.run();
                return super.performAccessibilityAction(action, arguments);
            }
        };
        search.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        search.setTextColor(textColor);
        search.setHintText(getString(R.string.Search));
        search.setSupportRtlHint(true);
        search.setHintColor(hintColor);
        search.setCursorColor(Theme.getColor(Theme.key_featuredStickers_addButton, fragment.getResourceProvider()));
        search.setCursorSize(dp(18));
        search.setCursorWidth(1.5f);
        search.setBackground(null);
        search.setPadding(0, 0, 0, 0);
        search.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        search.setGravity(LayoutHelper.getAbsoluteGravityStart() | Gravity.CENTER_VERTICAL);
        search.setOnEditorActionListener((v, actionId, event) -> true);
        search.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) AndroidUtilities.hideKeyboard(v);
        });
        searchRow.addView(search, LayoutHelper.createFrameRelatively(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.START, 61, 0, 48, 0));
        ImageView clear = new ImageView(context);
        clear.setScaleType(ImageView.ScaleType.CENTER);
        clear.setImageResource(R.drawable.ic_close_white);
        clear.setColorFilter(hintColor, PorterDuff.Mode.SRC_IN);
        clear.setBackground(Theme.createSelectorDrawable(Theme.multAlpha(textColor, .12f), Theme.RIPPLE_MASK_CIRCLE_20DP));
        clear.setContentDescription(getString(R.string.ClearButton));
        clear.setOnClickListener(v -> search.setText(""));
        searchRow.addView(clear, LayoutHelper.createFrameRelatively(36, 36, Gravity.END | Gravity.CENTER_VERTICAL, 0, 0, 12, 0));
        if (Build.VERSION.SDK_INT >= 30) {
            languages.addView(searchRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
            View divider = new View(context);
            divider.setBackgroundColor(Theme.multAlpha(textColor, .10f));
            languages.addView(divider, new LinearLayout.LayoutParams(LayoutHelper.MATCH_PARENT, 1));
        }
        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout items = new LinearLayout(context);
        items.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(items);
        languages.addView(scroll, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
        int provider = TranslationOptions.defaultProvider();
        String defaultLanguage = TranslationLanguages.map(provider, TranslationOptions.defaultLanguage());
        Locale locale = Locale.forLanguageTag(defaultLanguage);
        ActionBarMenuSubItem defaultItem = action(fragment, items, LocaleController.formatString(R.string.TranslationDefault, locale.getDisplayName(locale)), () -> {
            close.run();
            session.translateDefault(fragment, message);
        });
        var list = TranslationLanguages.list(provider);
        for (TranslationLanguages.Language language : list) {
            action(fragment, items, TranslationLanguages.label(language.nativeName(), language.pinned()), () -> {
                close.run();
                session.translate(fragment, message, TranslationOptions.defaults(language.code()));
            });
        }
        TextView empty = new TextView(context);
        empty.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        empty.setTextColor(hintColor);
        empty.setGravity(Gravity.CENTER);
        empty.setText(getString(R.string.NoResult));
        items.addView(empty, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 96));
        TextWatcherImpl filter = new TextWatcherImpl() {
            @Override
            public void afterTextChanged(Editable e) {
                String q = e.toString().trim().toLowerCase(Locale.ROOT);
                items.setMinimumWidth(items.getWidth());
                scroll.setMinimumHeight(scroll.getHeight());
                clear.setVisibility(e.length() > 0 ? View.VISIBLE : View.GONE);
                defaultItem.setVisibility(q.isEmpty() ? View.VISIBLE : View.GONE);
                boolean found = false;
                for (int i = 0; i < list.size(); i++) {
                    TranslationLanguages.Language language = list.get(i);
                    boolean match = q.isEmpty() ? !language.code().equals(defaultLanguage) : language.matches(q);
                    items.getChildAt(i + 1).setVisibility(match ? View.VISIBLE : View.GONE);
                    found |= match;
                }
                empty.setVisibility(found ? View.GONE : View.VISIBLE);
                scroll.scrollTo(0, 0);
            }
        };
        search.addTextChangedListener(filter);
        filter.afterTextChanged(search.getText());
        return languages;
    }

    @SuppressWarnings("DataFlowIssue")
    private static int addPage(ActionBarPopupWindowLayout parent, ActionBarPopupWindowLayout page) {
        int index = parent.addViewToSwipeBack(page);
        page.getSwipeBack().setOnWidthUpdateListener(width -> parent.getSwipeBack().setNewForegroundWidth(index, width));
        page.getSwipeBack().setOnHeightUpdateListener(height -> parent.getSwipeBack().setNewForegroundHeight(index, height, false));
        return index;
    }

    @SuppressWarnings("DataFlowIssue")
    private static ActionBarPopupWindowLayout page(BaseFragment fragment, ActionBarPopupWindowLayout parent, BlurredBackgroundDrawableViewFactory backgroundFactory, int flags) {
        ActionBarPopupWindowLayout page = new ActionBarPopupWindowLayout(fragment.getContext(), 0, fragment.getResourceProvider(), ActionBarPopupWindowLayout.FLAG_USE_SWIPEBACK | flags);
        PopupSwipeBackLayout swipeBack = parent.getSwipeBack();
        swipeBack.setForegroundBackground(backgroundFactory.create(swipeBack, true).setColorProvider(BlurredBackgroundProviderImpl.messageMenuBackground(fragment.getResourceProvider())));
        page.setFitItems(true);
        page.getSwipeBack().addOnSwipeBackProgressListener((layout, toProgress, progress) -> parent.getSwipeBack().setSwipeBackDisallowed(progress > 0));
        ActionBarMenuSubItem back = action(fragment, page, getString(R.string.Back), () -> parent.getSwipeBack().closeForeground());
        back.setTextAndIcon(getString(R.string.Back), R.drawable.msg_arrow_back);
        GapView gap = new GapView(fragment.getContext(), fragment.getResourceProvider());
        gap.setColor(Theme.multAlpha(Theme.getColor(Theme.key_actionBarDefaultSubmenuItem, fragment.getResourceProvider()), 0.06f));
        page.addView(gap, LayoutHelper.createLinear(-1, 8));
        return page;
    }

    private static ActionBarMenuSubItem action(BaseFragment fragment, ViewGroup page, CharSequence title, Runnable click) {
        ActionBarMenuSubItem item = new ActionBarMenuSubItem(fragment.getContext(), false, false, fragment.getResourceProvider());
        item.setMinimumWidth(dp(200));
        item.setTextAndIcon(title, 0);
        if (click != null) {
            item.setOnClickListener(view -> click.run());
        }
        page.addView(item);
        return item;
    }
}
