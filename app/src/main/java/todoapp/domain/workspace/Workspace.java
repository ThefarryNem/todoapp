package todoapp.domain.workspace;

import java.time.Instant;

import todoapp.domain.workspace.WorkspaceName;

public record Workspace(
		long id,
		WorkspaceName workspaceName,
		long ownerId,
		Instant createdAt) {
}
