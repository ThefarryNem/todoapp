package todoapp.domain.tag;

import java.util.List;

public class BadTagNameException extends Exception {
	public List<TagNameViolation> violations() {
		return violations;
	}

	public BadTagNameException(List<TagNameViolation> violations, String message) {
		super(message);
	}

	private List<TagNameViolation> violations;
}
