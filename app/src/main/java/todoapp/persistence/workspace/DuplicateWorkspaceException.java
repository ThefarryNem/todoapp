package todoapp.persistence.workspace;

public class DuplicateWorkspaceException extends Exception {
	private long userId;
	private String workspaceName;

	public DuplicateWorkspaceException(long ofUserId, String workspaceName, String message, Throwable cause) {
		super(message, cause);
	}

	public long ofUserId() {
		return userId;
	}

	public String workspaceName() {
		return workspaceName;
	}
}
