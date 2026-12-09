package nu.gpu.aoigram.news;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.StickerEmptyView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalFragment;
import org.telegram.ui.NewsHiddenChannelsActivity;

import java.util.ArrayList;
import java.util.Locale;

public class HiddenAddedChannelsActivity extends UniversalFragment {

    private static final int SEARCH_FROM = 7;

    private final Runnable onChanged;
    private ArrayList<Long> hidden;
    private StickerEmptyView emptyView;
    private ActionBarMenuItem searchItem;
    private String query;

    public HiddenAddedChannelsActivity(Runnable onChanged) {
        this.onChanged = onChanged;
    }

    @Override
    public boolean onFragmentCreate() {
        hidden = HiddenAddedChannels.get(currentAccount);
        for (Long chatId : hidden) {
            if (getMessagesController().getChat(chatId) != null) continue;
            TLRPC.Chat chat = getMessagesStorage().getChatSync(chatId);
            if (chat != null) getMessagesController().putChat(chat, true);
        }
        return super.onFragmentCreate();
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        query = "";
        setHasOwnBackground(true);
        fragmentView = super.createView(context);
        listView.setSections();
        listView.setSectionsDrawBackground(true);
        emptyView = new StickerEmptyView(context, null, StickerEmptyView.STICKER_TYPE_SEARCH, getResourceProvider());
        emptyView.title.setText(getString(R.string.NewsSettingsHiddenEmpty));
        emptyView.subtitle.setVisibility(View.GONE);
        emptyView.showProgress(false, false);
        contentView.addView(emptyView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        listView.setEmptyView(emptyView);
        searchItem = simpleActionBar.createMenu().addItem(0, R.drawable.outline_header_search).setIsSearchField(true).setActionBarMenuItemSearchListener(new ActionBarMenuItem.ActionBarMenuItemSearchListener() {
            @Override
            public void onSearchCollapse() {
                search("");
                updateSearchVisibility();
            }

            @Override
            public void onTextChanged(EditText editText) {
                search(editText.getText().toString().trim());
            }
        });
        searchItem.setSearchFieldHint(getString(R.string.Search));
        updateSearchVisibility();
        return fragmentView;
    }

    private void search(String text) {
        query = text.toLowerCase(Locale.ROOT);
        emptyView.title.setText(getString(query.isEmpty() ? R.string.NewsSettingsHiddenEmpty : R.string.NoResult));
        listView.adapter.update(true);
    }

    private void updateSearchVisibility() {
        searchItem.setVisibility(hidden.size() >= SEARCH_FROM ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onInsets(int left, int top, int right, int bottom) {
        emptyView.setPadding(0, top + ActionBar.getCurrentActionBarHeight(), 0, bottom);
    }

    @Override
    protected RecyclerListView getListViewForSimpleGlass() {
        return listView;
    }

    @Override
    public boolean isSupportEdgeToEdge() {
        return true;
    }

    @Override
    protected CharSequence getTitle() {
        return getString(R.string.HiddenAddedChannels);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        for (Long chatId : hidden) {
            TLRPC.Chat chat = getMessagesController().getChat(chatId);
            String username = ChatObject.getPublicUsername(chat);
            if (query.isEmpty() || chat != null && chat.title.toLowerCase(Locale.ROOT).contains(query) || username != null && username.toLowerCase(Locale.ROOT).contains(query)) {
                items.add(NewsHiddenChannelsActivity.ChannelRow.of(chatId, this::showMenu));
            }
        }
        if (!items.isEmpty()) items.add(UItem.asShadow(getString(R.string.HiddenAddedChannelsInfo)));
    }

    private void showMenu(long chatId, View anchor) {
        ItemOptions.makeOptions(this, anchor)
                .setScrimViewBackground(Theme.createRoundRectDrawable(dp(16), getThemedColor(Theme.key_windowBackgroundWhite)))
                .setDimAlpha(0x33)
                .setGravity(LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT)
                .add(R.drawable.msg_message, getString(R.string.NewsSettingsShowInNews), () -> unhide(chatId))
                .add(R.drawable.msg_viewintopic, getString(R.string.OpenChannel2), () -> openChannel(chatId))
                .show();
    }

    private void unhide(long chatId) {
        hidden.remove(chatId);
        HiddenAddedChannels.unhide(currentAccount, chatId);
        onChanged.run();
        listView.adapter.update(true);
        if (!searchItem.isSearchFieldVisible()) updateSearchVisibility();
        TLRPC.Chat chat = getMessagesController().getChat(chatId);
        if (chat == null) return;
        CharSequence text = AndroidUtilities.replaceTags(LocaleController.formatString(R.string.ChannelUnhiddenInAdded, chat.title));
        BulletinFactory.of(this).createSimpleBulletin(R.raw.news_thumb_up, text).show();
    }

    private void openChannel(long chatId) {
        Bundle args = new Bundle();
        args.putLong("chat_id", chatId);
        if (getMessagesController().checkCanOpenChat(args, this)) presentFragment(new ChatActivity(args));
    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {
        if (item.dialogId != 0) openChannel(item.dialogId);
    }

    @Override
    protected boolean onLongClick(UItem item, View view, int position, float x, float y) {
        return false;
    }
}
