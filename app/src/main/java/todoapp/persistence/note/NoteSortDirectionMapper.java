package todoapp.persistence.note;

import todoapp.domain.note.NoteSortDirection;

public class NoteSortDirectionMapper {
	private NoteSortDirectionMapper() {
	}

	public static String toSql(NoteSortDirection direction) {
		return switch (direction) {
			case ASCENDING -> "ASC";
			case DESCENDING -> "DESC";
		};
	}
}
