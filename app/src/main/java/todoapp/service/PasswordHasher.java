package todoapp.service;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

public class PasswordHasher {
	private final int ITERATIONS = 600_000;
	private final int KEY_BITS = 256;

	public PasswordHasher() {
	}

	// derive key from salt
	private byte[] deriveKey(char[] password, byte[] salt, int iterations) throws Exception {
		PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_BITS);
		try {
			var factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
			return factory.generateSecret(spec).getEncoded();
		} finally {
			spec.clearPassword();
		}
	}

	public String hashPassword(char[] password) throws Exception {
		// generate salt
		byte[] salt = new byte[16];
		new SecureRandom().nextBytes(salt);

		byte[] derivedKey = deriveKey(password, salt, ITERATIONS);
		Base64.Encoder encoder = Base64.getEncoder().withoutPadding();
		return ITERATIONS + ":" + encoder.encodeToString(salt) + ":" + encoder.encodeToString(derivedKey);
	}

	public boolean verifyPassword(char[] password, String stored) throws Exception {
		String[] p = stored.split(":");

		// parse stored string
		int iterations = Integer.parseInt(p[0]);
		byte[] salt = Base64.getDecoder().decode(p[1]);
		byte[] expectedKey = Base64.getDecoder().decode(p[2]);

		byte[] actualKey = deriveKey(password, salt, iterations);
		return MessageDigest.isEqual(expectedKey, actualKey);
	}
}
