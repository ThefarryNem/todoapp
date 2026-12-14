package todoapp.security.password;

public interface PasswordHasher {
	String algorithmName();

	HashedPassword hash(char[] password);

	boolean verify(char[] password, HashedPassword stored);

	boolean needsParamUpgrade(HashedPassword hash);
}
