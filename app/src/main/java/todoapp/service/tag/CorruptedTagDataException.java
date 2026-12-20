package todoapp.service.tag;

import java.util.List;

import todoapp.domain.tag.TagNameViolation;

public class CorruptedTagDataException extends RuntimeException {
	private final long tagId;
	private final List<TagNameViolation> violations;

	public long tagId() {
		return tagId;
	}

	public List<TagNameViolation> violations() {
		return List.copyOf(violations);
	}

	public CorruptedTagDataException(long tagId, List<TagNameViolation> violations, Throwable cause) {
		super("", cause);
		this.tagId = tagId;
		this.violations = violations;
	}
}
