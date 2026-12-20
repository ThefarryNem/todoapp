package todoapp.web.note;

import java.util.Locale;
import todoapp.domain.note.NoteSortField;

public final class NoteSortFieldMapper {

	private NoteSortFieldMapper() {
	}

	public static NoteSortField parseOrDefault(String raw) {
		if (raw == null || raw.isBlank()) {
			return NoteSortField.PRIORITY;
		}
		return switch (raw.toUpperCase(Locale.ROOT)) {
			case "PRIORITY" -> NoteSortField.PRIORITY;
			case "STATUS" -> NoteSortField.STATUS;
			case "DEADLINE" -> NoteSortField.DEADLINE;
			case "CREATED_AT" -> NoteSortField.CREATED_AT;
			case "LAST_UPDATED_AT" -> NoteSortField.LAST_UPDATED_AT;
			default -> NoteSortField.PRIORITY;
		};
	}

	public static String toBundleKeyValue(NoteSortField field) {
		return switch (field) {
			case PRIORITY -> "note.col.priority";
			case STATUS -> "note.col.status";
			case DEADLINE -> "note.col.deadline";
			case CREATED_AT -> "note.col.createdAt";
			case LAST_UPDATED_AT -> "note.col.lastUpdatedAt";
		};
	}
}
