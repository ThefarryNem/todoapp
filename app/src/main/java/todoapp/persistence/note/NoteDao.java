package todoapp.persistence.note;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import todoapp.persistence.note.NoteData;
import todoapp.persistence.note.NoteData;
import todoapp.domain.note.NoteSortDirection;
import todoapp.domain.note.NoteSortField;

public final class NoteDao {
	public NoteEntity create(Connection connection, NoteData.Create data)
			throws SQLException {
		String sql = """
				WITH relevant_workspace_row AS (
				    UPDATE workspaces
				    SET last_note_number = last_note_number + 1
				    WHERE id = ?
				    RETURNING last_note_number
				)
				INSERT INTO notes (
				    workspace_id, note_number, title, body, description, deadline,
				    priority, status, created_by, last_updated_by
				)
				SELECT ?, relevant_workspace_row.last_note_number, ?, ?, ?, ?, ?, ?, ?, ?
				FROM relevant_workspace_row
				RETURNING id, workspace_id, note_number, title, body, description,
				          deadline, priority, status, created_by, created_at,
				          last_updated_by, last_updated_at
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, data.workspaceId());
			statement.setLong(2, data.workspaceId());
			statement.setString(3, data.title());
			statement.setString(4, data.body());
			statement.setString(5, data.description());
			statement.setObject(6, data.deadline() == null
					? null
					: data.deadline().atOffset(ZoneOffset.UTC));
			statement.setInt(7, PriorityMapper.toDatabaseValue(data.priority()));
			statement.setString(8, StatusMapper.toDatabaseValue(data.status()));
			statement.setLong(9, data.actorId());
			statement.setLong(10, data.actorId());

			try (var result = statement.executeQuery()) {
				if (!result.next()) {
					throw new SQLException(
							"Creating note failed: workspace was not found");
				}
				return map(result);
			}
		}
	}

	public Optional<NoteEntity> findById(Connection connection, long noteId)
			throws SQLException {
		String sql = """
				SELECT id, workspace_id, note_number, title, body, description,
				       deadline, priority, status, created_by, created_at,
				       last_updated_by, last_updated_at
				FROM notes
				WHERE id = ?
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, noteId);

			try (var result = statement.executeQuery()) {
				return result.next()
						? Optional.of(map(result))
						: Optional.empty();
			}
		}
	}

	public List<NoteEntity> findByWorkspaceId(
			Connection connection,
			long workspaceId,
			NoteSortField sortBy,
			NoteSortDirection dir)
			throws SQLException {
		String sql = """
				SELECT id, workspace_id, note_number, title, body, description,
				       deadline, priority, status, created_by, created_at,
				       last_updated_by, last_updated_at
				FROM notes
				WHERE workspace_id = ?
				ORDER BY %s
				""".formatted(getOrderByClauseString(sortBy, dir));

		var notes = new ArrayList<NoteEntity>();

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);

			try (var result = statement.executeQuery()) {
				while (result.next()) {
					notes.add(map(result));
				}
			}
		}

		return notes;
	}

	public Optional<NoteEntity> findByWorkspaceIdAndNoteNumber(
			Connection connection,
			long workspaceId,
			int noteNumber)
			throws SQLException {
		String sql = """
				SELECT id, workspace_id, note_number, title, body, description,
				       deadline, priority, status, created_by, created_at,
				       last_updated_by, last_updated_at
				FROM notes
				WHERE workspace_id = ? AND note_number = ?
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);
			statement.setInt(2, noteNumber);

			try (var result = statement.executeQuery()) {
				return result.next()
						? Optional.of(map(result))
						: Optional.empty();
			}
		}
	}

	public Optional<NoteEntity> update(
			Connection connection,
			long noteId,
			NoteData.Update data,
			Instant expectedLastUpdatedAt) throws SQLException {
		String sql = """
				UPDATE notes
				SET title = ?,
				    body = ?,
				    description = ?,
				    deadline = ?,
				    priority = ?,
				    status = ?,
				    last_updated_at = now(),
				    last_updated_by = ?
				WHERE id = ? and last_updated_at = ?
				RETURNING id, workspace_id, note_number, title, body, description,
				          deadline, priority, status, created_by, created_at,
				          last_updated_by, last_updated_at
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setString(1, data.title());
			statement.setString(2, data.body());
			statement.setString(3, data.description());
			statement.setObject(4, data.deadline() == null
					? null
					: data.deadline().atOffset(ZoneOffset.UTC));
			statement.setInt(5, PriorityMapper.toDatabaseValue(data.priority()));
			statement.setString(6, StatusMapper.toDatabaseValue(data.status()));
			statement.setLong(7, data.actorId());
			statement.setLong(8, noteId);
			statement.setObject(9, expectedLastUpdatedAt == null
					? null
					: expectedLastUpdatedAt.atOffset(ZoneOffset.UTC));

			try (var result = statement.executeQuery()) {
				return result.next()
						? Optional.of(map(result))
						: Optional.empty();
			}
		}
	}

	public boolean delete(
			Connection connection,
			long noteId)
			throws SQLException {
		String sql = "DELETE FROM notes WHERE id = ?";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, noteId);
			return statement.executeUpdate() == 1;
		}
	}

	private static String getOrderByClauseString(
			NoteSortField sortBy,
			NoteSortDirection dir) {
		String d = NoteSortDirectionMapper.toSql(dir);
		String primary = switch (sortBy) {
			case PRIORITY -> "priority " + d;
			case STATUS -> "CASE status"
					+ " WHEN 'not_started' THEN 0"
					+ " WHEN 'in_progress' THEN 1"
					+ " WHEN 'completed'    THEN 2"
					+ " END " + d;
			case DEADLINE -> "deadline " + d + " NULLS LAST";
			case CREATED_AT -> "created_at " + d;
			case LAST_UPDATED_AT -> "last_updated_at " + d;
		};
		return primary + ", note_number ASC";
	}

	private static NoteEntity map(ResultSet result) throws SQLException {
		var deadlineOffsetDateTime = result.getObject("deadline", OffsetDateTime.class);
		var deadline = deadlineOffsetDateTime == null ? null : deadlineOffsetDateTime.toInstant();
		return new NoteEntity(
				result.getLong("id"),
				result.getLong("workspace_id"),
				result.getInt("note_number"),
				result.getString("title"),
				result.getString("body"),
				result.getString("description"),
				deadline,
				PriorityMapper.fromDatabaseValue(result.getInt("priority")),
				StatusMapper.fromDatabaseValue(result.getString("status")),
				result.getLong("created_by"),
				result.getObject("created_at", OffsetDateTime.class).toInstant(),
				result.getObject("last_updated_at", OffsetDateTime.class).toInstant(),
				result.getLong("last_updated_by"));
	}
}
