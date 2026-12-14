package todoapp.security.password;

import java.util.Base64;

public record HashedPassword(String algorithmName, String params, byte[] salt, byte[] hash) {
	public String format() {
		return String.format("%s:%s:%s:%s", algorithmName, params, salt, hash);
	}

	public static HashedPassword parse(String str) {
		var split = str.split(":");
		var decoder = Base64.getDecoder();

		var algorithmName = split[0];
		var iterations = split[1];
		var salt = decoder.decode(split[2]);
		var hash = decoder.decode(split[3]);

		return new HashedPassword(algorithmName, iterations, salt, hash);
	}
}
