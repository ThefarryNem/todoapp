package todoapp.service.authorization;

import todoapp.domain.workspace.member.Role;

public class CannotAssignOwnerRoleException extends Exception {
	private final long workspaceId;
	private final long actorId;

	public long actorId() {
		return actorId;
	}

	public long workspaceId() {
		return workspaceId;
	}

	public CannotAssignOwnerRoleException(long workspaceId, long actorId) {
		this.workspaceId = workspaceId;
		this.actorId = actorId;
	}
}
