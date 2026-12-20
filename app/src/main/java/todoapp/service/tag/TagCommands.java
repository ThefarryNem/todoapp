package todoapp.service.tag;

import java.util.List;

public final class TagCommands {
    private TagCommands() {}

    public record Create(long workspaceId, String tagName) {}

    public record Delete(long workspaceId, long tagId) {}

    public record AddToNote(long workspaceId, long noteId, long tagId) {}

    public record RemoveFromNote(long workspaceId, long noteId, long tagId) {}

    public record SetNoteTags(long workspaceId, long noteId, List<Long> tagIds) {}
}

