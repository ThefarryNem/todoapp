package todoapp.security.password;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class PasswordService {
	private final Map<String, PasswordHasher> algorithmNameToHashers;
	private final PasswordHasher currentHasher;

	public PasswordService(PasswordHasher current, PasswordHasher... others) {
		currentHasher = current;

		algorithmNameToHashers = new HashMap<>();
		algorithmNameToHashers.put(current.algorithmName(), current);
		for (PasswordHasher hasher : others)
			algorithmNameToHashers.put(hasher.algorithmName(), hasher);
	}

	public HashedPassword hash(char[] password) {
		return currentHasher.hash(password);
	}

	public MatchResult verify(char[] password, String storedHash) {
		HashedPassword stored;
		try {
			stored = HashedPassword.parse(storedHash);
		} catch (IllegalArgumentException e) {
			Logger.getLogger(PasswordService.class.getName()).log(Level.INFO, "error while parsing hashed password", e);
			return MatchResult.MALFORMED;
		}

		var hasher = algorithmNameToHashers.get(stored.algorithmName());
		if (hasher == null) {
			return MatchResult.UNSUPPORTED_ALGORITHM;
		}
		if (!hasher.verify(password, stored)) {
			return MatchResult.MISMATCH;
		}

		boolean hashUpToDate = currentHasher.algorithmName().equals(stored.algorithmName())
				&& currentHasher.needsParamUpgrade(stored);

		return hashUpToDate ? MatchResult.MATCH : MatchResult.MATCH_NEEDS_REHASH;
	}

	public enum MatchResult {
		MATCH,
		MATCH_NEEDS_REHASH,
		MISMATCH,
		MALFORMED,
		UNSUPPORTED_ALGORITHM
	}
}
