package todoapp.security.password;

import java.util.List;
import java.util.Objects;

public record PasswordViolation(PasswordError error, List<Object> args) {
	public PasswordViolation {
		args = Objects.requireNonNullElse(args, List.of());
	}

	public static PasswordViolation of(PasswordError error, Object... args) {
		return new PasswordViolation(error, List.of(args));
	}
}
