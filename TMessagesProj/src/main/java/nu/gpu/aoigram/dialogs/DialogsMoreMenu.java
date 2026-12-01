package nu.gpu.aoigram.dialogs;

import static org.telegram.messenger.LocaleController.getString;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ItemOptions;
import org.telegram.ui.NewsActivity;
import org.telegram.ui.web.SearchEngine;
import org.telegram.ui.web.WebBrowserSettings;

import nu.gpu.aoigram.tabs.MainTabs;

public final class DialogsMoreMenu {

    public static void addMenu(BaseFragment fragment, ItemOptions o) {
        o.setSwipebackGravity(true, false);
        ItemOptions more = o.makeSwipeback().setMinWidth(196);
        more.add(R.drawable.msg_arrow_back, getString(R.string.Back), Theme.key_actionBarDefaultTitle, () -> {
            o.closeSwipeback();
            o.dismiss();
        });
        more.addGap();
        more.add(R.drawable.msg_language, getString(R.string.Browser), Theme.key_actionBarDefaultTitle, () -> {
            o.dismiss();
            Browser.openInTelegramBrowser(fragment.getParentActivity(), "https://" + AndroidUtilities.getHostAuthority(SearchEngine.getCurrent().search_url), null);
        });
        more.getLastView().setOnLongClickListener(v -> {
            o.dismiss();
            fragment.presentFragment(new WebBrowserSettings(null));
            return true;
        });
        if (MainTabs.isSecondTabHidden() && fragment.getMessagesController().newsFeedAllowed()) {
            more.add(R.drawable.outline_news_24, getString(R.string.NewsTitle), Theme.key_actionBarDefaultTitle, () -> {
                o.dismiss();
                fragment.presentFragment(new NewsActivity());
            });
        }
        more.add(R.drawable.player_new_order, getString(R.string.SortBy), Theme.key_actionBarDefaultTitle, () -> {
            o.dismiss();
            UnreadFirstSort.show(fragment);
        });
        more.addGap();
        more.add(R.drawable.msg_stats, getString(R.string.Statistics), Theme.key_actionBarDefaultTitle, () -> {
            o.dismiss();
            ChatStatistics.show(fragment);
        });
        o.addGap();
        o.add(R.drawable.iv_media_dots, getString(R.string.MoreMenu), () -> o.openSwipeback(more));
        o.getLast().setRightIcon(R.drawable.msg_arrowright);
    }
}
