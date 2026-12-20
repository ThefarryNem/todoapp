package todoapp.service.user;

public class AuthenticationException extends Exception {
	private final long userId;

	public AuthenticationException(long forUserId, String message) {
		super(message);
		this.userId = forUserId;
	}

	public long forUserId() {
		return userId;
	}
}
