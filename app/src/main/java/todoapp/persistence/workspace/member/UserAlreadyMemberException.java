package todoapp.persistence.workspace.member;

public class UserAlreadyMemberException extends Exception {
	private final long workspaceId;
	private final long userId;

	public long workspaceId() {
		return workspaceId;
	}

	public long userId() {
		return userId;
	}

	public UserAlreadyMemberException(long workspaceId, long userId, Throwable cause) {
		super(cause);
		this.workspaceId = workspaceId;
		this.userId = userId;
	}
}
