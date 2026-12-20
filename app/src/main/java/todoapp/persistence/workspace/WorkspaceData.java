package todoapp.persistence.workspace;

import todoapp.domain.workspace.WorkspaceName;

public final class WorkspaceData {
	public record Create(
			WorkspaceName workspaceName,
			long actorId) {
	}

	public record Update(
			WorkspaceName workspaceName) {
	}

	private WorkspaceData() {
	}
}
