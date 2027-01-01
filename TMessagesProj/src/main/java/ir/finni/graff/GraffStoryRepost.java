package ir.finni.graff;

import org.telegram.ui.Stories.recorder.StoryEntry;

/**
 * Item 47: repost a story without the "reposted from" quote: the downloaded media of the story is
 * opened in the editor as a new story. Only for stories the author allows to share (public,
 * screenshots allowed - the same rule as saving stories); otherwise the normal repost stays.
 */
public final class GraffStoryRepost {

    private GraffStoryRepost() {
    }

    public static boolean isEnabled() {
        return GraffConfig.getFlag(GraffConfig.KEY_STORY_REPOST_NO_QUOTE, false);
    }

    /** Hook in PeerStoriesView.openRepostStory after StoryEntry.repostStoryItem. */
    public static void apply(StoryEntry entry, boolean allowed) {
        if (entry == null || !allowed || !isEnabled() || entry.file == null || !entry.file.exists()) {
            return;
        }
        entry.isRepost = false;
        entry.repostPeer = null;
        entry.repostStoryId = 0;
        entry.repostMedia = null;
        entry.repostCaption = null;
    }
}
