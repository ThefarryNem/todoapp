package todoapp.service.workspace;

import java.util.List;

import todoapp.domain.workspace.WorkspaceNameViolation;

public class CorruptWorkspaceDataException extends RuntimeException {
	private final long workspaceId;
	private final List<WorkspaceNameViolation> violations;

	public long workspaceId() {
		return workspaceId;
	}

	public List<WorkspaceNameViolation> violations() {
		return violations;
	}

	public CorruptWorkspaceDataException(long workspaceId, List<WorkspaceNameViolation> violations, Throwable cause) {
		super("Stored workspace name violates the current policy", cause);
		this.workspaceId = workspaceId;
		this.violations = List.copyOf(violations);
	}
}
