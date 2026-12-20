package todoapp.persistence.note;

import java.sql.SQLException;

import todoapp.domain.note.Priority;

public class PriorityMapper {
	private PriorityMapper() {
	}

	public static Priority fromDatabaseValue(int value) throws SQLException {
		return switch (value) {
			case 1 -> Priority.LOW;
			case 2 -> Priority.MEDIUM;
			case 3 -> Priority.HIGH;
			default -> throw new SQLException(
					"Unknown priority database value: " + value);
		};
	}

	public static int toDatabaseValue(Priority priority) {
		return switch (priority) {
			case LOW -> 1;
			case MEDIUM -> 2;
			case HIGH -> 3;
		};
	}
}
