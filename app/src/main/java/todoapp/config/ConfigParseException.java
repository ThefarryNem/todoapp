package todoapp.config;

public class ConfigParseException extends Exception {
	public ConfigParseException(String message, Throwable cause) {
		super(message, cause);
	}

	public ConfigParseException(String message) {
		super(message);
	}

}
