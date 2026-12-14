package todoapp.service;

public class TagTooLongException extends Exception {
	public TagTooLongException(String message) {
		super(message);
	}
}
