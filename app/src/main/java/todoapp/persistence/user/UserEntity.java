package todoapp.persistence.user;

import java.time.Instant;

public record UserEntity(long id, String email, Instant createdAt) {
}
