package todoapp.security.password;

public record Pbkdf2HasherConfig(int iterations, int saltBytes, int keyBytes) {
	public Pbkdf2HasherConfig {
		if (iterations < 100_000)
			throw new IllegalArgumentException("iteration count < 100_100");
		if (saltBytes < 16)
			throw new IllegalArgumentException("saltBytes < 16");
		if (keyBytes < 32)
			throw new IllegalArgumentException("keyBytes < 0");
	}
}
