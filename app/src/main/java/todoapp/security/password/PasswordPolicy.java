package todoapp.security.password;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class PasswordPolicy {
	private static final int MIN_PASSWORD_LENGTH = 12;
	private static final int MAX_PASSWORD_BYTES = 72;

	public static PasswordValidationResult validate(String password) {
		var errors = new ArrayList<PasswordViolation>();
		if (password.length() < MIN_PASSWORD_LENGTH)
			errors.add(PasswordViolation.of(PasswordError.TOO_SHORT, MIN_PASSWORD_LENGTH));

		if (password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES)
			errors.add(PasswordViolation.of(PasswordError.TOO_LONG_BYTES, MAX_PASSWORD_BYTES));

		if (!password.matches(".*[A-Z].*"))
			errors.add(PasswordViolation.of(PasswordError.MISSING_UPPERCASE));

		if (!password.matches(".*[a-z].*"))
			errors.add(PasswordViolation.of(PasswordError.MISSING_LOWERCASE));

		if (!password.matches(".*[0-9].*"))
			errors.add(PasswordViolation.of(PasswordError.MISSING_DIGIT));

		return new PasswordValidationResult(errors);
	}
}
