package todoapp.persistence.user;

public final class UserData {
	private UserData() {
	}

	// Data used when inserting a user.
	public record Create(String email, String passwordHash) {
	}

	// Data used when changing a password hash.
	public record UpdatePasswordHash(String newHash, String oldHash) {
	}
}
