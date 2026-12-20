package todoapp.persistence.initializer;

public final class SchemaInitializationException extends RuntimeException {
	public SchemaInitializationException(String message, Throwable cause) {
		super(message, cause);
	}

	public SchemaInitializationException(String message) {
		super(message);
	}

}
