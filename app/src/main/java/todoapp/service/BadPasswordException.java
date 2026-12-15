package todoapp.service;

import java.util.List;

import todoapp.security.password.PasswordViolation;

public class BadPasswordException extends Exception {
	private final List<PasswordViolation> errors;

	public BadPasswordException(String message, List<PasswordViolation> errors) {
		super(message);
		this.errors = errors;
	}

	public List<PasswordViolation> errors() {
		return errors;
	}
}
