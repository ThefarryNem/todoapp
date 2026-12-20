package todoapp.domain.tag;

public class TagNameTooLongException extends Exception {
	public int tagLength() {
		return length;
	}

	public int maxLength() {
		return maxLength;
	}

	public TagNameTooLongException(int tagLength, int maxTagLength, String message) {
		super(message);
		this.length = tagLength;
		this.maxLength = maxTagLength;
	}

	private int length;
	private int maxLength;
}
