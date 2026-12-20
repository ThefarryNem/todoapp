package todoapp.domain.workspace;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

public final class WorkspaceName {
	public static final int MAX_LENGTH = 100;
	private static final Pattern VALID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._~-]*");

	private final String value;

	public WorkspaceName(String value) throws BadWorkspaceNameException {
		this.value = Objects.requireNonNull(value);
		List<WorkspaceNameViolation> errors = collectErrors(value);
		if (!errors.isEmpty()) {
			throw new BadWorkspaceNameException(
					errors, "Invalid workspace name");
		}
	}

	public String value() {
		return value;
	}

	private static List<WorkspaceNameViolation> collectErrors(String raw) {
		var errors = new ArrayList<WorkspaceNameViolation>();
		if (raw == null || raw.isBlank()) {
			errors.add(WorkspaceNameViolation.of(WorkspaceNameError.REQUIRED));
			return errors;
		}
		if (raw.length() > MAX_LENGTH) {
			errors.add(WorkspaceNameViolation.of(WorkspaceNameError.TOO_LONG, MAX_LENGTH));
		}
		if (!VALID.matcher(raw).matches()) {
			errors.add(WorkspaceNameViolation.of(WorkspaceNameError.INVALID_CHARS));
		}
		return errors;
	}
}
