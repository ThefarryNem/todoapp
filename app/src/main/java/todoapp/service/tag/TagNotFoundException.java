package todoapp.service.tag;

public class TagNotFoundException extends Exception {
	private long workspaceId;
	private long id;

	public long workspaceId() {
		return workspaceId;
	}

	public long id() {
		return id;
	}

	public TagNotFoundException(long workspaceId, long id, String message) {
		super(message);
		this.workspaceId = workspaceId;
		this.id = id;
	}
}
