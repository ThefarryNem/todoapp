package todoapp.persistence.user;

public class DuplicateEmailException extends Exception {
	public DuplicateEmailException(String email, Throwable cause) {
		super(email, cause);
	}
}
