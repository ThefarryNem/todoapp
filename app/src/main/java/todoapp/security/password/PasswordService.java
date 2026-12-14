package todoapp.security.password;

import java.util.HashMap;
import java.util.Map;

public final class PasswordService {
	private final Map<String, PasswordHasher> algorithNameToHashers;
	private final PasswordHasher currentHasher;

	public PasswordService(PasswordHasher current, PasswordHasher... others) {
		currentHasher = current;

		algorithNameToHashers = new HashMap<>();
		algorithNameToHashers.put(current.algorithmName(), current);
		for (PasswordHasher hasher : others)
			algorithNameToHashers.put(hasher.algorithmName(), hasher);
	}

	public HashedPassword hash(char[] password) {
		return currentHasher.hash(password);
	}

	public MatchResult verify(char[] password, String storedHash) {
		HashedPassword stored;
		try {
			stored = HashedPassword.parse(storedHash);
		} catch (IllegalArgumentException e) {
			return MatchResult.MALFORMED;
		}

		var hasher = algorithNameToHashers.get(stored.algorithmName());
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
		MATCH, MATCH_NEEDS_REHASH, MISMATCH, MALFORMED, UNSUPPORTED_ALGORITHM
	}
}
