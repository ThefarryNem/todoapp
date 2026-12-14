package todoapp.security.password;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class Pbkdf2PasswordHasher implements PasswordHasher {
	private final Pbkdf2HasherConfig cfg;
	private final SecureRandom random;

	public Pbkdf2PasswordHasher(Pbkdf2HasherConfig cfg) {
		this.cfg = cfg;
		random = new SecureRandom();
	}

	@Override
	public String algorithmName() {
		return "PBKDF2WithHmacSHA256";
	}

	protected byte[] derive(char[] password, byte[] salt, int iterations) {
		PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, cfg.keyBytes());
		try {
			var factory = SecretKeyFactory.getInstance(algorithmName());
			return factory.generateSecret(spec).getEncoded();
		} catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
			throw new PasswordVerificationFailedException("Failed to derive key to verify password", e);
		} finally {
			spec.clearPassword();
		}
	}

	@Override
	public HashedPassword hash(char[] password) {
		byte[] salt = new byte[cfg.saltBytes()];
		random.nextBytes(salt);
		byte[] derived = derive(password, salt, cfg.iterations());
		return new HashedPassword(algorithmName(), Integer.toString(cfg.iterations()), salt, derived);
	}

	@Override
	public boolean verify(char[] password, HashedPassword stored) {
		if (!algorithmName().equals(stored.algorithmName())) {
			throw new HashAlgorithmMismatchException(String.format("Tried to use %s to verify password hashed with %s",
					algorithmName(), stored.algorithmName()));
		}

		int storedIterations = Integer.parseInt(stored.params());
		byte[] derived = derive(password, stored.salt(), storedIterations);
		return MessageDigest.isEqual(derived, stored.hash());
	}

	@Override
	public boolean needsParamUpgrade(HashedPassword password) {
		return cfg.iterations() > Integer.parseInt(password.params());
	}
}
