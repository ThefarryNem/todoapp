package todoapp.persistence.user;

import java.time.Instant;

public record UserWithCredentialsEntity(
		long id,
		String email,
		String passwordHash,
		Instant createdAt) {
}
