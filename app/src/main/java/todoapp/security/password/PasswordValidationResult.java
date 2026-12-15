package todoapp.security.password;

import java.util.List;

public class PasswordValidationResult {
	private List<PasswordViolation> errors;

	PasswordValidationResult(List<PasswordViolation> errors) {
		this.errors = errors;
	}

	public List<PasswordViolation> errors() {
		return errors;
	}

	public boolean valid() {
		return errors.isEmpty();
	}

}
