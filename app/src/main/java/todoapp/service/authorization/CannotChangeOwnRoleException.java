package todoapp.service.authorization;

public final class CannotChangeOwnRoleException
		extends Exception {
	private final long userId;

	public long userId() {
		return userId;
	}

	public CannotChangeOwnRoleException(long userId) {
		this.userId = userId;
	}
}
