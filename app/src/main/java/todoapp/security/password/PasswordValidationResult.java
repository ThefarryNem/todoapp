package todoapp.security.password;

import java.util.List;

public class PasswordValidationResult {
	private List<String> errors;

	PasswordValidationResult(List<String> errors) {
		this.errors = errors;
	}

	public List<String> errors() {
		return errors;
	}

	public boolean valid() {
		return errors.isEmpty();
	}

}
