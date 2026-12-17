package nu.gpu.aoigram.translate;

import static org.telegram.messenger.LocaleController.getString;

import android.text.TextUtils;

import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.TranslateController;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.RequestDelegate;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Components.TranslateAlert2;
import org.telegram.ui.NewsSettings;
import org.telegram.ui.NewsTranslator;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;

import nu.gpu.aoigram.config.AoiConfig;
import nu.gpu.aoigram.utils.ErrorFeedback;

public final class FeedTranslation {

    public static final int FOR_YOU = 0;
    public static final int ADDED = 1;
    public static final int ALL = 2;

    private static final Set<Integer> notified = new HashSet<>();

    public static boolean translates(boolean added) {
        int feeds = AoiConfig.translatedFeeds.get();
        return feeds == ALL || feeds == (added ? ADDED : FOR_YOU);
    }

    public static String feedsLabel(int feeds) {
        return getString(switch (feeds) {
            case ADDED -> R.string.Added;
            case ALL -> R.string.TranslatedFeedsAll;
            default -> R.string.NewsForYou;
        });
    }

    public static boolean available(int account) {
        return TranslationOptions.defaultProvider() != TranslationOptions.TELEGRAM || UserConfig.getInstance(account).isPremium();
    }

    public static String targetLanguage(int account) {
        int provider = TranslationOptions.defaultProvider();
        if (provider == TranslationOptions.TELEGRAM) return NewsTranslator.target(account);
        String picked = NewsSettings.getTranslateTarget(account);
        return TranslationLanguages.map(provider, TextUtils.isEmpty(picked) ? TranslationOptions.defaultLanguage() : picked);
    }

    public static void translate(TranslationTask task, int account, TLRPC.Message post, String language, RequestDelegate done) {
        TranslationOptions options = TranslationOptions.defaults(language);
        String unavailable = ChatAutoTranslation.unavailable(options, language);
        if (unavailable != null) {
            task.post(() -> {
                disable(account, unavailable);
                done.run(null, null);
            });
            return;
        }
        TLRPC.TL_textWithEntities source = new TLRPC.TL_textWithEntities();
        source.text = post.message;
        source.entities = post.entities;
        TranslationService.translate(task, account, source, options, null, (result, error) -> {
            if (error != null && ChatAutoTranslation.isFatal(task.httpCode)) {
                disable(account, error);
            } else if (error != null && notified.add(task.httpCode)) {
                ErrorFeedback.show(error, false);
            }
            TLRPC.TL_messages_translateResult response = new TLRPC.TL_messages_translateResult();
            response.result.add(result);
            done.run(response, null);
        });
    }

    public static void resetErrors() {
        notified.clear();
    }

    private static void disable(int account, String error) {
        if (!NewsSettings.isTranslateEnabled(account)) return;
        NewsSettings.setTranslate(account, false, false);
        NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.newsSettingsUpdated);
        ErrorFeedback.show(error, false);
    }

    public static ArrayList<TranslateController.Language> languages() {
        int provider = TranslationOptions.defaultProvider();
        if (provider == TranslationOptions.TELEGRAM) return TranslateController.getLanguages();
        ArrayList<TranslateController.Language> result = new ArrayList<>();
        for (TranslationLanguages.Language language : TranslationLanguages.list(provider)) {
            result.add(language(language.code(), language.nativeName()));
        }
        result.sort(Comparator.comparing(language -> language.displayName, Collator.getInstance(LocaleController.getInstance().getCurrentLocale())));
        return result;
    }

    public static ArrayList<TranslateController.Language> suggestedLanguages() {
        int provider = TranslationOptions.defaultProvider();
        if (provider == TranslationOptions.TELEGRAM) return TranslateController.getSuggestedLanguages(null);
        ArrayList<TranslateController.Language> result = new ArrayList<>();
        for (TranslationLanguages.Language language : TranslationLanguages.list(provider)) {
            if (language.pinned()) {
                result.add(language(language.code(), language.nativeName()));
            }
        }
        for (TranslateController.Language language : TranslateController.getSuggestedLanguages(null)) {
            if (TranslationLanguages.supports(provider, language.code)) {
                result.add(language(TranslationLanguages.map(provider, language.code), language.ownDisplayName));
            }
        }
        return result;
    }

    private static TranslateController.Language language(String code, String nativeName) {
        TranslateController.Language language = new TranslateController.Language();
        language.code = code;
        language.displayName = TranslateAlert2.appLanguageNameCapital(code);
        language.ownDisplayName = nativeName;
        return language;
    }
}
