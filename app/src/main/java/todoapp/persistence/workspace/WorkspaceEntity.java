package todoapp.persistence.workspace;

import java.time.Instant;

public record WorkspaceEntity(
		long id,
		String workspaceName,
		long createdBy,
		Instant createdAt) {
}
