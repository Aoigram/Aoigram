package nu.gpu.aoigram.settings;

import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.view.View;

import org.telegram.messenger.R;
import org.telegram.ui.Components.AlertsCreator;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Dictation.SpeechSettingsActivity;

import java.util.ArrayList;

import nu.gpu.aoigram.chat.VideoMessageCamera;
import nu.gpu.aoigram.config.AoiConfig;
import nu.gpu.aoigram.config.BoolConfig;
import nu.gpu.aoigram.config.IntConfig;
import nu.gpu.aoigram.messages.DoubleTap;
import nu.gpu.aoigram.messages.DoubleTapPreview;
import nu.gpu.aoigram.messages.StickerSizePreview;
import nu.gpu.aoigram.reactions.PinnedReactions;

public final class AoiChatSettingsActivity extends BaseAoiSettingsActivity {

    private static final int PINNED_REACTIONS = 1;
    private static final int MESSAGE_MENU = 2;
    private static final int CONFIRMATIONS = 3;
    private static final int GROUP_MESSAGE_MENU = 4;
    private static final int SPEECH_TO_TEXT = 5;
    private static final int PULL_UP_TO_SWITCH = 6;

    private static final Option[] MESSAGE_MENU_OPTIONS = {
            new Option(AoiConfig.showCopyPhoto, R.string.CopyPhoto),
            new Option(AoiConfig.showSave, R.string.Save),
            new Option(AoiConfig.showRepeat, R.string.Repeat),
            new Option(AoiConfig.showReport, R.string.ReportChat),
            new Option(AoiConfig.showClear, R.string.Clear),
            new Option(AoiConfig.showDetails, R.string.MessageDetails),
    };
    private static final Option[] CONFIRMATION_OPTIONS = {
            new Option(AoiConfig.repeatConfirm, R.string.RepeatConfirm),
            new Option(AoiConfig.previewRecording, R.string.PreviewRecording),
            new Option(AoiConfig.botCommandConfirm, R.string.BotCommandConfirm),
    };
    private static final Option[] PULL_UP_TO_SWITCH_OPTIONS = {
            new Option(AoiConfig.pullToNextChannel, R.string.ChannelsTab),
            new Option(AoiConfig.pullToNextTopic, R.string.Topics),
    };

    private StickerSizeCell stickerSizeCell;
    private StickerSizePreview stickerSizePreview;
    private DoubleTapPreview doubleTapPreview;
    private GroupMessageMenuCell groupMessageMenuCell;

    @Override
    protected CharSequence getActionBarTitle() {
        return getString(R.string.AoiChatSettings);
    }

    @Override
    protected String getSettingsPageKey() {
        return AoiSettingsDeepLink.CHAT_PAGE;
    }

    @Override
    protected void onCreateSettingsView(Context context) {
        stickerSizePreview = new StickerSizePreview(context, this);
        stickerSizeCell = new StickerSizeCell(context, stickerSizePreview::update);
        doubleTapPreview = new DoubleTapPreview(context, this);
        doubleTapPreview.setActions(AoiConfig.doubleTapIncomingAction.get(), AoiConfig.doubleTapOutgoingAction.get(), false);
        groupMessageMenuCell = new GroupMessageMenuCell(context, this);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        UItem stickerSizeItem = UItem.asCustom(stickerSizeCell, 112);
        stickerSizeItem.text = getString(R.string.StickerSize);
        stickerSizeItem.object = AoiConfig.stickerSize;
        items.add(stickerSizeItem);
        items.add(UItem.asCustom(stickerSizePreview));
        items.add(UItem.asShadow(null));
        items.add(asConfigCheck(AoiConfig.showOnlineStatus, R.string.ShowOnlineStatus, R.string.ShowOnlineStatusInfo));
        addGroup(items, adapter, PULL_UP_TO_SWITCH, 0, R.string.PullUpToSwitch, PULL_UP_TO_SWITCH_OPTIONS);
        items.add(asConfigCheck(AoiConfig.hideShareButton, R.string.HideShareButton));
        items.add(asConfigCheck(AoiConfig.hideKeyboardOnScroll, R.string.HideKeyboardOnScroll));
        items.add(asConfigCheck(AoiConfig.hideChannelBottomBar, R.string.HideChannelBottomBar));
        items.add(UItem.asShadow(null));
        items.add(UItem.asButton(PINNED_REACTIONS, R.drawable.msg_pin, getString(R.string.PinnedReactions), PinnedReactions.getLabel()));
        items.add(UItem.asButton(SPEECH_TO_TEXT, R.drawable.menu_feature_voice, getString(R.string.SpeechToTextPageTitle), TranscriptionSettings.summary(currentAccount)));
        items.add(UItem.asShadow(null));
        items.add(UItem.asHeader(getString(R.string.DoubleTapActions)));
        items.add(asDoubleTapAction(R.string.IncomingMessages, AoiConfig.doubleTapIncomingAction));
        UItem outgoingItem = asDoubleTapAction(R.string.OutgoingMessages, AoiConfig.doubleTapOutgoingAction);
        outgoingItem.hideDivider = true;
        items.add(outgoingItem);
        items.add(UItem.asCustom(doubleTapPreview));
        items.add(UItem.asShadow(null));
        items.add(UItem.asHeader(getString(R.string.VoipCamera)));
        items.add(asConfigCheck(AoiConfig.disableInstantCamera, R.string.DisableInstantCamera));
        UItem videoMessageCameraItem = UItem.asButton(0, getString(R.string.VideoMessageCamera), VideoMessageCamera.getLabel(AoiConfig.videoMessageCamera.get()));
        videoMessageCameraItem.object = AoiConfig.videoMessageCamera;
        items.add(videoMessageCameraItem);
        items.add(UItem.asShadow(null));
        UItem groupMessageMenuItem = UItem.asCustom(GROUP_MESSAGE_MENU, groupMessageMenuCell);
        groupMessageMenuItem.text = getString(R.string.GroupMessageMenu);
        items.add(groupMessageMenuItem);
        items.add(UItem.asShadow(getString(R.string.GroupMessageMenuInfo)));
        addGroup(items, adapter, MESSAGE_MENU, R.drawable.msg_list, R.string.MessageMenu, MESSAGE_MENU_OPTIONS);
        addGroup(items, adapter, CONFIRMATIONS, R.drawable.msg2_ask_question, R.string.Confirmations, CONFIRMATION_OPTIONS);
        items.add(UItem.asShadow(null));
    }

    private UItem asDoubleTapAction(int titleResId, IntConfig config) {
        UItem item = UItem.asButton(0, getString(titleResId), DoubleTap.getLabel(config.get()));
        item.object = config;
        return item;
    }

    @Override
    protected String getItemKey(UItem item) {
        if (item.id == PINNED_REACTIONS) {
            return AoiSettingsDeepLink.PINNED_REACTIONS_PAGE;
        } else if (item.id == SPEECH_TO_TEXT) {
            return AoiSettingsDeepLink.SPEECH_TO_TEXT_PAGE;
        } else if (item.id == GROUP_MESSAGE_MENU) {
            return AoiConfig.groupMessageMenu.getKey();
        }
        return super.getItemKey(item);
    }

    @Override
    protected void onConfigToggled(BoolConfig config) {
        if (config == AoiConfig.showOnlineStatus) {
            stickerSizePreview.updateOnlineStatus();
        }
    }

    @Override
    protected void onItemClick(UItem item, View view, int position, float x, float y) {
        if (item.id == PINNED_REACTIONS) {
            presentFragment(new AoiPinnedReactionsActivity());
        } else if (item.id == SPEECH_TO_TEXT) {
            presentFragment(new SpeechSettingsActivity());
        } else if (item.object == AoiConfig.videoMessageCamera) {
            String[] labels = new String[VideoMessageCamera.REAR + 1];
            for (int type = VideoMessageCamera.DEFAULT; type <= VideoMessageCamera.REAR; type++) {
                labels[type] = VideoMessageCamera.getLabel(type);
            }
            showDialog(AlertsCreator.createSingleChoiceDialog(getParentActivity(), labels, getString(R.string.VideoMessageCamera), AoiConfig.videoMessageCamera.get(), (dialog, which) -> {
                AoiConfig.videoMessageCamera.set(which);
                listView.adapter.update(true);
            }));
        } else if (item.object == AoiConfig.doubleTapIncomingAction || item.object == AoiConfig.doubleTapOutgoingAction) {
            IntConfig config = (IntConfig) item.object;
            String[] labels = new String[DoubleTap.DELETE + 1];
            for (int action = DoubleTap.NONE; action <= DoubleTap.DELETE; action++) {
                labels[action] = DoubleTap.getLabel(action);
            }
            showDialog(AlertsCreator.createSingleChoiceDialog(getParentActivity(), labels, item.text.toString(), config.get(), (dialog, which) -> {
                config.set(which);
                doubleTapPreview.setActions(AoiConfig.doubleTapIncomingAction.get(), AoiConfig.doubleTapOutgoingAction.get(), true);
                listView.adapter.update(true);
            }));
        } else {
            super.onItemClick(item, view, position, x, y);
        }
    }
}
