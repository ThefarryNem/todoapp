package todoapp.persistence.note;

import java.sql.SQLException;

import todoapp.domain.note.Status;

public class StatusMapper {
	private StatusMapper() {
	}

	public static Status fromDatabaseValue(String value) throws SQLException {
		return switch (value) {
			case "not_started" -> Status.NOT_STARTED;
			case "in_progress" -> Status.IN_PROGRESS;
			case "completed" -> Status.COMPLETED;
			default -> throw new SQLException(
					"Unknown status database value: " + value);
		};
	}

	public static String toDatabaseValue(Status status) {
		return switch (status) {
			case NOT_STARTED -> "not_started";
			case IN_PROGRESS -> "in_progress";
			case COMPLETED -> "completed";
		};
	}
}
