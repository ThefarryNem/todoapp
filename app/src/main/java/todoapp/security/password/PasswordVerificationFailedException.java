package todoapp.security.password;

public class PasswordVerificationFailedException extends RuntimeException {
	public PasswordVerificationFailedException(String message, Throwable cause) {
		super(message, cause);
	}
}
