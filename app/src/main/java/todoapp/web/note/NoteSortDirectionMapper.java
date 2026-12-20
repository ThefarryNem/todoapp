package todoapp.web.note;

import java.util.Locale;
import todoapp.domain.note.NoteSortDirection;

public final class NoteSortDirectionMapper {

	private NoteSortDirectionMapper() {
	}

	public static NoteSortDirection parseOrDefault(String raw) {
		if (raw == null || raw.isBlank()) {
			return NoteSortDirection.DESCENDING;
		}
		return switch (raw.toUpperCase(Locale.ROOT)) {
			case "ASCENDING", "ASC" -> NoteSortDirection.ASCENDING;
			case "DESCENDING", "DESC" -> NoteSortDirection.DESCENDING;
			default -> NoteSortDirection.DESCENDING;
		};
	}

	public static String toBundleKeyValue(NoteSortDirection dir) {
		return switch (dir) {
			case ASCENDING -> "note.sort.direction.ascending";
			case DESCENDING -> "note.sort.direction.descending";
		};
	}
}
