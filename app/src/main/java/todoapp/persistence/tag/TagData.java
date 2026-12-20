package todoapp.persistence.tag;

import todoapp.domain.tag.TagName;

public final class TagData {
	private TagData() {
	}

	public record Create(TagName tagName) {
	}
}
