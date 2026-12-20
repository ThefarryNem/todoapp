package todoapp.domain.user;

import java.time.Instant;

public record User(long id, String email, Instant createdAt) {}
