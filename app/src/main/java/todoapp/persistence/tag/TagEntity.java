package todoapp.persistence.tag;

public record TagEntity(long id, long workspaceId, String tagName) {
}
