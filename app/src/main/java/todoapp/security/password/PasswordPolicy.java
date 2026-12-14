package todoapp.security.password;

import java.util.ArrayList;

public class PasswordPolicy {
	private final int minPasswordLength = 12;

	public PasswordValidationResult validate(String password) {
		var errors = new ArrayList<String>();
		if (password.length() < minPasswordLength)
			errors.add("Must be at least 12 characters");

		if (!password.matches(".*[A-Z].*"))
			errors.add("Must contain an uppercase letter");

		if (!password.matches(".*[a-z].*"))
			errors.add("Must contain an uppercase letter");

		if (!password.matches(".*[0-9].*"))
			errors.add("Must contain a digit");

		return new PasswordValidationResult(errors);
	}
}
