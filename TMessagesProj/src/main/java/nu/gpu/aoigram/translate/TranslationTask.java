package nu.gpu.aoigram.translate;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.tgnet.ConnectionsManager;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class TranslationTask {

    private final Set<Runnable> cancellations = ConcurrentHashMap.newKeySet();
    private volatile boolean cancelled;
    public int httpCode;

    public void addTelegram(int account, int id) {
        onCancel(() -> ConnectionsManager.getInstance(account).cancelRequest(id, true));
    }

    public void onCancel(Runnable action) {
        cancellations.add(action);
        if (cancelled && cancellations.remove(action)) {
            action.run();
        }
    }

    public void post(Runnable action) {
        post(action, 0);
    }

    public void post(Runnable action, long delay) {
        AndroidUtilities.runOnUIThread(() -> {
            if (!cancelled) {
                action.run();
            }
        }, delay);
    }

    public void cancel() {
        cancelled = true;
        for (Runnable action : cancellations) {
            if (cancellations.remove(action)) {
                action.run();
            }
        }
    }
}
