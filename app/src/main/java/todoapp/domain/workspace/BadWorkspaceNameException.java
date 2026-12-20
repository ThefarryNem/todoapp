package todoapp.domain.workspace;

import java.util.List;

public class BadWorkspaceNameException extends Exception {
	private final List<WorkspaceNameViolation> violations;

	public BadWorkspaceNameException(List<WorkspaceNameViolation> violations, String message) {
		super(message);
		this.violations = violations;
	}

	public List<WorkspaceNameViolation> violations() {
		return violations;
	}
}
