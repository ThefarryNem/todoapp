package todoapp.security.password;

import java.util.Base64;
import java.util.Base64.Decoder;
import java.util.Base64.Encoder;
import java.util.logging.Level;
import java.util.logging.Logger;

public record HashedPassword(String algorithmName, String params, byte[] salt, byte[] hash) {
	private static final Encoder ENCODER = Base64.getEncoder().withoutPadding();
	private static final Decoder DECODER = Base64.getDecoder();

	public String format() {
		return String.format(
				"%s:%s:%s:%s",
				algorithmName,
				params,
				ENCODER.encodeToString(salt),
				ENCODER.encodeToString(hash));
	}

	public static HashedPassword parse(String str) {
		var split = str.split(":", -1);

		if (split.length != 4)
			throw new IllegalArgumentException("Malformed hashed password: expected 4 fields, got " + split.length);

		var algorithmName = split[0];
		var params = split[1];
		var salt = DECODER.decode(split[2]);
		var hash = DECODER.decode(split[3]);

		return new HashedPassword(algorithmName, params, salt, hash);
	}
}
