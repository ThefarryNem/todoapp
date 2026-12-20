package todoapp.service.authorization;

public class WorkspaceMembershipRequiredException extends Exception {
	private long workspaceId;
	private long actorId;

	public long workspaceId() {
		return workspaceId;
	}

	public long actorId() {
		return actorId;
	}

	public WorkspaceMembershipRequiredException(long workspaceId, long actorId) {
		this.workspaceId = workspaceId;
		this.actorId = actorId;
	}
}
