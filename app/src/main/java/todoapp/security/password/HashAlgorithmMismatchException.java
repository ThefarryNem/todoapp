package todoapp.security.password;

public class HashAlgorithmMismatchException extends RuntimeException {
	public HashAlgorithmMismatchException(String message) {
		super(message);
	}
}
