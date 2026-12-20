package todoapp.domain.workspace;

import java.util.List;
import java.util.Objects;

public record WorkspaceNameViolation(WorkspaceNameError error, List<Object> args) {
	public WorkspaceNameViolation {
		args = args == null ? List.of() : List.copyOf(args);
	}

	public static WorkspaceNameViolation of(WorkspaceNameError error, Object... args) {
		return new WorkspaceNameViolation(error, List.of(args));
	}
}
