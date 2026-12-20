package todoapp.service.workspace;

import java.util.List;

import todoapp.domain.workspace.Workspace;

public record WorkspaceListing(
		List<Workspace> workspaces,
		int skippedCorruptCount) {

	public WorkspaceListing {
		workspaces = List.copyOf(workspaces);
	}

	public boolean isComplete() {
		return skippedCorruptCount == 0;
	}
}
