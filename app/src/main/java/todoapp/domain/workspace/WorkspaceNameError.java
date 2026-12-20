package todoapp.domain.workspace;

public enum WorkspaceNameError {
	REQUIRED("workspace.error.nameRequired"),
	TOO_LONG("workspace.error.nameTooLong"),
	INVALID_CHARS("workspace.error.nameInvalid");

	private final String messageKey;

	WorkspaceNameError(String messageKey) {
		this.messageKey = messageKey;
	}

	public String messageKey() {
		return messageKey;
	}
}
