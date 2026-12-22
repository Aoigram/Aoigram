package nu.gpu.aoigram.settings;

import android.net.Uri;

import androidx.annotation.Nullable;

import java.util.Locale;

public final class AoiSettingsDeepLink {

    public static final String HOST = "aoi";
    static final String MAIN_PAGE = "main";
    static final String GENERAL_PAGE = "general";
    static final String APPEARANCE_PAGE = "appearance";
    static final String TRANSLATOR_PAGE = "translator";
    static final String LLM_PAGE = "translator-llm";
    static final String PROMPTS_PAGE = "translator-prompts";
    static final String USER_PROMPT_PAGE = "translator-user-prompt";
    static final String CHAT_PAGE = "chat";
    static final String PINNED_REACTIONS_PAGE = "pinned-reactions";
    static final String SPEECH_TO_TEXT_PAGE = "speech-to-text";
    static final String TRANSCRIPTION_PROMPT_PAGE = "speech-to-text-prompt";
    static final String OTHER_PAGE = "other";
    static final String ABOUT_PAGE = "about";
    static final String DEVELOPER_PAGE = "dev";

    private AoiSettingsDeepLink() {
    }

    static String create(String pageKey, String itemKey) {
        return new Uri.Builder()
                .scheme("tg")
                .authority(HOST)
                .appendPath(pageKey)
                .appendQueryParameter("r", itemKey)
                .build()
                .toString();
    }

    @Nullable
    public static BaseAoiSettingsActivity createFragment(String pageKey, @Nullable String itemKey) {
        BaseAoiSettingsActivity fragment = switch (pageKey.toLowerCase(Locale.ROOT)) {
            case "", MAIN_PAGE -> new AoiSettingsActivity();
            case GENERAL_PAGE -> new AoiGeneralSettingsActivity();
            case APPEARANCE_PAGE -> new AoiAppearanceSettingsActivity();
            case TRANSLATOR_PAGE -> new AoiTranslatorSettingsActivity();
            case LLM_PAGE -> new AoiLlmSettingsActivity();
            case PROMPTS_PAGE -> AoiPromptActivity.systemPrompt();
            case USER_PROMPT_PAGE -> AoiPromptActivity.userPrompt();
            case CHAT_PAGE -> new AoiChatSettingsActivity();
            case PINNED_REACTIONS_PAGE -> new AoiPinnedReactionsActivity();
            case TRANSCRIPTION_PROMPT_PAGE -> AoiPromptActivity.transcriptionPrompt();
            case OTHER_PAGE -> new AoiOtherSettingsActivity();
            case ABOUT_PAGE -> new AoiAboutSettingsActivity();
            case DEVELOPER_PAGE -> new AoiDeveloperSettingsActivity();
            default -> null;
        };
        return fragment == null ? null : fragment.setInitialItemKey(itemKey);
    }
}
