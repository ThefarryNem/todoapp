package todoapp.service.user;

import java.util.List;

import todoapp.security.password.PasswordViolation;

public class BadPasswordException extends Exception {
	private final List<PasswordViolation> violations;

	public BadPasswordException(List<PasswordViolation> violations) {
		this.violations = violations;
	}

	public List<PasswordViolation> violations() {
		return violations;
	}
}
