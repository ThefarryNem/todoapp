package todoapp.security.password;

public enum PasswordError {
	TOO_SHORT("password.error.tooShort"),
	TOO_LONG_BYTES("password.error.tooLongBytes"),
	MISSING_LOWERCASE("password.error.missngLowercase"),
	MISSING_UPPERCASE("password.error.missingUppercase"),
	MISSING_DIGIT("password.error.missingDigit");

	private final String messageKey;

	PasswordError(String messageKey) {
		this.messageKey = messageKey;
	}

	public String messageKey() {
		return messageKey;
	}
}
