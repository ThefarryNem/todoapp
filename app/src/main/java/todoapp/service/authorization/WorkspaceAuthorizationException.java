package todoapp.service.authorization;

import todoapp.domain.workspace.member.Role;

public class WorkspaceAuthorizationException extends Exception {
	private final long workspaceId;
	private final long actorId;
	private final Role minimumRole;

	public long actorId() {
		return actorId;
	}

	public long workspaceId() {
		return workspaceId;
	}

	public Role minimumRole() {
		return minimumRole;
	}

	public WorkspaceAuthorizationException(long workspaceId, long actorId, Role minimulRole) {
		this.workspaceId = workspaceId;
		this.actorId = actorId;
		this.minimumRole = minimulRole;
	}
}
