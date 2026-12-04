package nu.gpu.aoigram.translate;

import android.text.SpannableStringBuilder;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;

import org.telegram.messenger.Emoji;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.TranslateController;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AIEditorAlert;
import org.telegram.ui.Components.AiAlways;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.TranslateAlert2;

import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;

import nu.gpu.aoigram.config.AoiConfig;
import nu.gpu.aoigram.translate.TranslationService.ResultCallback;
import nu.gpu.aoigram.translate.llm.LlmSettings;

public final class AutoSendTranslation {

    public static final int TELEGRAM_AI = -1;
    private static final String KEY_PREFIX = "autoSendTranslation_";

    public static AiAlways.Setting setting(int provider, String language) {
        AiAlways.Setting setting = new AiAlways.Setting();
        setting.provider = provider;
        setting.tab = AIEditorAlert.TAB_TRANSLATE;
        setting.lang = language;
        setting.label = TranslateAlert2.capitalFirst(TranslateAlert2.languageName(language)) + " · " + providerName(provider);
        return setting;
    }

    public static AiAlways.Setting get(int account, long dialogId) {
        String value = AoiConfig.accountData(account).getString(KEY_PREFIX + dialogId, null);
        if (value == null) return null;
        int separator = value.indexOf(':');
        return setting(TranslationOptions.IDS.indexOf(value.substring(0, separator)), value.substring(separator + 1));
    }

    public static void set(int account, long dialogId, AiAlways.Setting setting) {
        if (setting != null && setting.provider != TELEGRAM_AI) {
            AoiConfig.accountData(account).edit().putString(KEY_PREFIX + dialogId, TranslationOptions.IDS.get(setting.provider) + ":" + setting.lang).apply();
        } else {
            AoiConfig.accountData(account).edit().remove(KEY_PREFIX + dialogId).apply();
        }
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.aiChatStyleUpdated, dialogId);
    }

    public static int defaultProvider() {
        int provider = TranslationOptions.defaultProvider();
        return provider == TranslationOptions.TELEGRAM ? TELEGRAM_AI : provider;
    }

    public static String providerName(int provider) {
        return provider == TELEGRAM_AI ? "Telegram AI" : TranslationOptions.NAMES[provider];
    }

    public static String resolveLanguage(int provider, String language) {
        String resolved = findSupportedLanguage(provider, language);
        if (resolved != null) return resolved;
        resolved = findSupportedLanguage(provider, AoiConfig.inputTranslationLanguage.get());
        return resolved != null ? resolved : "en";
    }

    private static String findSupportedLanguage(int provider, String language) {
        if (language == null || language.isEmpty()) return null;
        if (provider != TELEGRAM_AI) {
            return TranslationLanguages.supports(provider, language) ? TranslationLanguages.map(provider, language) : null;
        }
        String code = language.replace('_', '-').toLowerCase(Locale.ROOT);
        code = switch (code) {
            case "zh-hans", "zh-cn" -> "zh-cn";
            case "zh-hant", "zh-tw", "zh-hk" -> "zh-tw";
            case "iw" -> "he";
            case "jw" -> "jv";
            case "no" -> "nb";
            case "sr-cyrl", "sr-latn" -> "sr";
            case "fil" -> "tl";
            case "pt-pt" -> "pt";
            default -> code;
        };
        List<String> codes = TranslateController.getLanguages().stream().map(lng -> lng.code).toList();
        if (codes.contains(code)) return code;
        String base = code.split("-")[0];
        return codes.contains(base) ? base : null;
    }

    public static boolean hasTranslatableText(int account, CharSequence text) {
        TLRPC.TL_textWithEntities source = extractText(account, text);
        return !Emoji.fullyConsistsOfEmojis(source.text) && ChatAutoTranslation.hasTranslatableText(source.text, source.entities);
    }

    public static void translate(TranslationTask task, int account, long dialogId, MessageObject reply, CharSequence text, int provider, String language, ResultCallback<TLRPC.TL_textWithEntities> callback) {
        TLRPC.TL_textWithEntities source = extractText(account, text);
        TranslationOptions options = new TranslationOptions(provider, language);
        String context = dialogId != 0 ? MessagesController.getInstance(account).getTranslateController().aoiTranslationContext.collectInput(account, dialogId, reply, options) : null;
        TranslationService.translate(task, account, source, options, context, callback);
    }

    public static void showProviderMenu(ViewGroup container, View anchor, Theme.ResourcesProvider resourcesProvider, int selected, IntConsumer onSelect) {
        ItemOptions menu = ItemOptions.makeOptions(container, resourcesProvider, anchor);
        menu.setGravity(LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT);
        menu.setDrawScrim(false);
        menu.setOnTopOfScrim();
        menu.setDimAlpha(0x33);
        menu.setBlur(false, true);
        boolean llmConfigured = new LlmSettings().isConfigured();
        for (int i = 0; i < TranslationOptions.NAMES.length; i++) {
            if (i == TranslationOptions.TELEGRAM) continue;
            if (i == TranslationOptions.LLM && !llmConfigured && selected != TranslationOptions.LLM) continue;
            int provider = i;
            menu.addChecked(selected == provider, TranslationOptions.NAMES[i], () -> onSelect.accept(provider));
        }
        menu.addGap();
        menu.addChecked(selected == TELEGRAM_AI, providerName(TELEGRAM_AI), () -> onSelect.accept(TELEGRAM_AI));
        menu.show();
    }

    private static TLRPC.TL_textWithEntities extractText(int account, CharSequence text) {
        CharSequence[] message = {new SpannableStringBuilder(text)};
        TLRPC.TL_textWithEntities source = new TLRPC.TL_textWithEntities();
        source.entities = MediaDataController.getInstance(account).getEntities(message, true);
        source.text = message[0].toString();
        return source;
    }
}
