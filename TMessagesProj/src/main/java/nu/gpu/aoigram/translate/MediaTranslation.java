package nu.gpu.aoigram.translate;

import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.MessagesStorage;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stories;
import org.telegram.ui.Components.TranslateAlert2;

import nu.gpu.aoigram.utils.ErrorFeedback;

public final class MediaTranslation {

    public static TranslationTask translateStory(int account, TL_stories.StoryItem story, Runnable done) {
        TranslationTask task = new TranslationTask();
        TranslationOptions options = currentOptions();
        String signature = TranslationSignature.of(story, options);
        if (story.translatedText != null && signature.equals(story.aoiTranslationSignature)) {
            task.post(done);
            return task;
        }
        TLRPC.TL_textWithEntities text = new TLRPC.TL_textWithEntities();
        text.text = story.caption;
        text.entities = story.entities;
        TranslationService.translate(task, account, text, options, null, (result, error) -> {
            if (!signature.equals(TranslationSignature.of(story, currentOptions()))) {
                done.run();
                return;
            }
            story.translatedLng = options.language();
            story.translatedText = result;
            story.aoiTranslationSignature = error == null ? signature : null;
            if (error != null) {
                story.translated = false;
                ErrorFeedback.show(error, false);
            }
            MessagesController.getInstance(account).getStoriesController().getStoriesStorage().putStoryInternal(story.dialogId, story);
            done.run();
        });
        return task;
    }

    public static TranslationTask translatePhoto(int account, MessageObject message, Runnable done) {
        TranslationTask task = new TranslationTask();
        TranslationOptions options = currentOptions();
        String signature = TranslationSignature.of(message, options);
        if (message.messageOwner.translatedText != null && signature.equals(message.messageOwner.aoiTranslationSignature)) {
            task.post(done);
            return task;
        }
        TLRPC.TL_textWithEntities text = new TLRPC.TL_textWithEntities();
        text.text = message.messageOwner.message;
        text.entities = message.messageOwner.entities;
        String context = MessagesController.getInstance(account).getTranslateController().aoiTranslationContext.collect(message, options);
        long start = System.currentTimeMillis();
        TranslationService.translate(task, account, text, options, context, (result, error) -> {
            if (!signature.equals(TranslationSignature.of(message, currentOptions()))) {
                done.run();
                return;
            }
            message.messageOwner.translatedToLanguage = options.language();
            message.messageOwner.translatedText = result;
            message.messageOwner.aoiTranslationSignature = error == null ? signature : null;
            MessagesStorage.getInstance(account).updateMessageCustomParams(message.getDialogId(), message.messageOwner);
            if (error != null) ErrorFeedback.show(error, true);
            task.post(done, Math.max(0, 400L - (System.currentTimeMillis() - start)));
        });
        return task;
    }

    private static TranslationOptions currentOptions() {
        return TranslationOptions.defaults(TranslateAlert2.getToLanguage());
    }
}
