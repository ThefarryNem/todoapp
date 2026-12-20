package todoapp.service.workspace;

import todoapp.domain.workspace.member.Role;
import todoapp.domain.workspace.WorkspaceName;

public final class WorkspaceCommands {
	public record Create(WorkspaceName workspaceName) {
	}

	public record UpdateName(
			long workspaceId,
			WorkspaceName workspaceName) {
	}

	public record AddMember(
			long workspaceId,
			long userId,
			Role memberRole) {
	}

	public record UpdateMemberRole(
			long workspaceId,
			long userId,
			Role memberRole) {
	}

	private WorkspaceCommands() {
	}
}
