package nu.gpu.aoigram.settings;

import static org.telegram.messenger.LocaleController.getString;

import android.view.KeyEvent;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalFragment;
import org.telegram.ui.Dictation.DictationAsr;
import org.telegram.ui.Dictation.DictationController;
import org.telegram.ui.Gifts.GiftMarketMorphMenu;

import java.util.ArrayList;

import nu.gpu.aoigram.config.AoiConfig;
import nu.gpu.aoigram.transcription.Transcription;

public final class TranscriptionSettings {

    private static final int SERVICE = 1000;
    private static final int URL = 1001;
    private static final int ACCOUNT = 1002;
    private static final int KEY = 1003;
    private static final int MODEL = 1004;
    private static final int PROMPT = 1005;
    private static final int PREMIUM = 1006;

    private final UniversalFragment fragment;
    private TranscriptionServiceCell cell;

    public TranscriptionSettings(UniversalFragment fragment) {
        this.fragment = fragment;
    }

    public static boolean active() {
        return AoiConfig.transcription.get();
    }

    public static boolean deactivate() {
        if (!active()) return false;
        AoiConfig.transcription.set(false);
        return true;
    }

    static String name(Transcription.Provider provider) {
        return provider == Transcription.CUSTOM ? getString(R.string.LlmCustom) : provider.name();
    }

    static String summary(int account) {
        if (active()) return name(Transcription.provider());
        boolean local = DictationAsr.isLocalTranscriptionAvailable(account) && DictationAsr.isLocalTranscription(account);
        return getString(local ? R.string.SpeechToTextTranscriptionOnDevice : R.string.SpeechToTextTranscriptionCloud);
    }

    public void fillService(ArrayList<UItem> items) {
        if (cell == null) cell = new TranscriptionServiceCell(fragment.getContext(), this::showServices, () -> select(Transcription.provider()));
        cell.set(name(Transcription.provider()), active());
        items.add(UItem.asCustom(SERVICE, cell));
    }

    public void fillConfig(ArrayList<UItem> items) {
        Transcription.Provider provider = Transcription.provider();
        if (provider == Transcription.CUSTOM) items.add(UItem.asButton(URL, getString(R.string.LlmUrl), AoiConfig.transcriptionCustomUrl.get()));
        if (provider == Transcription.CLOUDFLARE) items.add(UItem.asButton(ACCOUNT, getString(R.string.TranscriptionCloudflareAccount), AoiConfig.transcriptionCloudflareAccount.get()));
        items.add(UItem.asButton(KEY, getString(provider == Transcription.CLOUDFLARE ? R.string.TranscriptionCloudflareToken : R.string.LlmKey), KeysDialog.summary(provider.key())));
        String model = provider.effectiveModel();
        boolean editable = provider.model() != null;
        items.add(UItem.asButton(MODEL, getString(R.string.LlmModel), editable ? model : model.substring(model.lastIndexOf('/') + 1)).setEnabled(editable));
        boolean shared = provider == Transcription.GROQ || provider == Transcription.OPENAI || provider == Transcription.GOOGLE_AI_STUDIO;
        items.add(UItem.asShadow(shared ? AndroidUtilities.replaceSingleTag(getString(R.string.TranscriptionSharedKeyInfo), () -> fragment.presentFragment(new AoiLlmSettingsActivity())) : null));
        if (provider == Transcription.GOOGLE_AI_STUDIO) {
            items.add(UItem.asButton(PROMPT, getString(R.string.TranscriptionPrompt), getString(AoiConfig.transcriptionPrompt.get().isEmpty() ? R.string.Default : R.string.LlmCustom)));
            items.add(UItem.asShadow(getString(R.string.TranscriptionPromptInfo)));
        }
        if (Transcription.canPreferTelegram()) {
            items.add(UItem.asCheck(PREMIUM, getString(R.string.TranscriptionPremium)).setChecked(AoiConfig.transcriptionPremium.get()));
            items.add(UItem.asShadow(getString(R.string.TranscriptionPremiumInfo)));
        }
    }

    public boolean onClick(UItem item) {
        Transcription.Provider provider = Transcription.provider();
        Runnable update = () -> fragment.listView.adapter.update(true);
        switch (item.id) {
            case URL -> BaseAoiSettingsActivity.editString(fragment, item.text, AoiConfig.transcriptionCustomUrl, "https://…/v1", update);
            case ACCOUNT -> BaseAoiSettingsActivity.editString(fragment, item.text, AoiConfig.transcriptionCloudflareAccount, "", update);
            case KEY -> new KeysDialog(fragment, item.text, provider.key(), provider.keyUrl(), update).show();
            case MODEL -> {
                if (provider.model() != null) BaseAoiSettingsActivity.editString(fragment, item.text, provider.model(), provider.defaultModel(), update);
            }
            case PROMPT -> fragment.presentFragment(AoiPromptActivity.transcriptionPrompt());
            case PREMIUM -> {
                AoiConfig.transcriptionPremium.toggle();
                updateTranscriptionLock();
                update.run();
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void select(Transcription.Provider provider) {
        AoiConfig.transcriptionProvider.set(provider.id());
        if (!active()) {
            AoiConfig.transcription.set(true);
            updateTranscriptionLock();
        }
        fragment.listView.adapter.update(true);
    }

    private void showServices() {
        ViewGroup container = (ViewGroup) fragment.getFragmentView();
        GiftMarketMorphMenu menu = new GiftMarketMorphMenu(fragment.getContext(), cell.name, fragment.getResourceProvider(), c -> {
            c.save();
            c.translate(fragment.listView.getX(), fragment.listView.getY());
            fragment.listView.draw(c);
            c.restore();
        });
        menu.setMinWidth(220).setAnchorFill(0).setKeepAnchorBackground(true);
        int textColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, fragment.getResourceProvider());
        Transcription.Provider current = Transcription.provider();
        for (Transcription.Provider provider : Transcription.PROVIDERS) {
            menu.addRow(DictationController.makeCheckRow(fragment.getContext(), name(provider), textColor, provider == current), 44, () -> select(provider));
        }
        menu.setFocusableInTouchMode(true);
        menu.setOnKeyListener((v, keyCode, event) -> {
            if (keyCode != KeyEvent.KEYCODE_BACK) return false;
            if (event.getAction() == KeyEvent.ACTION_UP) menu.close(null);
            return true;
        });
        container.addView(menu, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        menu.requestFocus();
        menu.open();
    }

    private static void updateTranscriptionLock() {
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated()) {
                NotificationCenter.getInstance(a).postNotificationName(NotificationCenter.updateTranscriptionLock);
            }
        }
    }
}
