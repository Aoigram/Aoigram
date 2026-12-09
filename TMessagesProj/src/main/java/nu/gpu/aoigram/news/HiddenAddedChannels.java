package nu.gpu.aoigram.news;

import android.text.TextUtils;

import java.util.ArrayList;

import nu.gpu.aoigram.config.AoiConfig;

public final class HiddenAddedChannels {

    private static final String KEY = "hiddenAddedChannels";

    public static ArrayList<Long> get(int account) {
        ArrayList<Long> ids = new ArrayList<>();
        String value = AoiConfig.accountData(account).getString(KEY, "");
        if (!value.isEmpty()) {
            for (String part : value.split(",")) {
                ids.add(Long.parseLong(part));
            }
        }
        return ids;
    }

    public static void hide(int account, long chatId) {
        ArrayList<Long> ids = get(account);
        ids.remove(chatId);
        ids.add(0, chatId);
        save(account, ids);
    }

    public static void unhide(int account, long chatId) {
        ArrayList<Long> ids = get(account);
        if (ids.remove(chatId)) save(account, ids);
    }

    private static void save(int account, ArrayList<Long> ids) {
        AoiConfig.accountData(account).edit().putString(KEY, TextUtils.join(",", ids)).apply();
    }
}
