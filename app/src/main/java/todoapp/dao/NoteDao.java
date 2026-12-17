package todoapp.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import todoapp.DatabaseStringEnum;
import todoapp.Dtos;
import todoapp.Dtos.Notes.CreateNoteRequestDto;
import todoapp.Dtos.Notes.NoteResponseDto;
import todoapp.Dtos.Notes.Priority;
import todoapp.Dtos.Notes.Status;
import todoapp.Dtos.Notes.UpdateNoteRequestDto;
import todoapp.pool.ConnectionPool;

public final class NoteDao {
	private final ConnectionPool pool;

	public NoteDao(ConnectionPool pool) {
		this.pool = pool;
	}

	public NoteResponseDto create(
			Connection connection,
			long workspaceId,
			CreateNoteRequestDto request) throws SQLException {
		String sql = """
				INSERT INTO notes (
				    workspace_id, title, body, description, deadline,
				    priority, status, created_by, last_updated_by
				)
				VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
				RETURNING id, workspace_id, title, body, description, deadline,
				          priority, status, created_by, created_at, updated_at
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);
			statement.setString(2, request.title());
			statement.setString(3, request.body());
			if (request.description().isEmpty()) {
				statement.setNull(4, Types.VARCHAR);
			} else {
				statement.setString(4, request.description().orElseThrow());
			}
			if (request.deadline().isEmpty()) {
				statement.setNull(5, Types.TIMESTAMP_WITH_TIMEZONE);
			} else {
				statement.setObject(5, request.deadline().orElseThrow());
			}
			statement.setString(6, request.priority().databaseName());
			statement.setString(7, request.status().databaseName());
			statement.setLong(8, request.createdById());
			statement.setLong(9, request.createdById());

			try (var resultSet = statement.executeQuery()) {
				if (!resultSet.next()) {
					throw new SQLException("Creating note returned no row");
				}
				return mapNote(resultSet);
			}
		}
	}

	public Optional<NoteResponseDto> findById(long noteId) throws SQLException, InterruptedException {
		String sql = """
				SELECT id, workspace_id, title, body, description, deadline,
				       priority, status, created_by, created_at, last_updated_by, updated_at
				FROM notes
				WHERE id = ?
				""";

		try (var connection = pool.getConnection();
				var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, noteId);

			try (var resultSet = statement.executeQuery()) {
				return resultSet.next()
						? Optional.of(mapNote(resultSet))
						: Optional.empty();
			}
		}
	}

	public List<NoteResponseDto> findByWorkspaceId(long workspaceId)
			throws SQLException, InterruptedException {
		String sql = """
				SELECT id, workspace_id, title, body, description, deadline,
				       priority, status, created_by, created_at, last_updated_by, updated_at
				FROM notes
				WHERE workspace_id = ?
				ORDER BY updated_at DESC, id
				""";

		var notes = new ArrayList<NoteResponseDto>();

		try (var connection = pool.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);

			try (ResultSet result = statement.executeQuery()) {
				while (result.next()) {
					notes.add(mapNote(result));
				}
			}
		}

		return notes;
	}

	public Optional<Dtos.Notes.NoteResponseDto> update(
			Connection connection,
			long noteId,
			UpdateNoteRequestDto request) throws SQLException {
		String sql = """
				UPDATE notes
				SET title = ?,
				    body = ?,
				    description = ?,
				    deadline = ?,
				    priority = ?,
				    status = ?,
				    updated_at = now(),
					last_updated_by = ?
				WHERE id = ?
				RETURNING id, workspace_id, title, body, description, deadline,
				          priority, status, created_by, created_at, last_updated_by, updated_at
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setString(1, request.title());
			statement.setString(2, request.body());

			if (request.description().isEmpty()) {
				statement.setNull(3, Types.VARCHAR);
			} else {
				statement.setString(3, request.description().orElseThrow());
			}

			if (request.deadline().isEmpty()) {
				statement.setNull(4, Types.TIMESTAMP_WITH_TIMEZONE);
			} else {
				statement.setObject(4, request.deadline().orElseThrow());
			}

			statement.setString(5, request.priority().databaseName());
			statement.setString(6, request.status().databaseName());
			statement.setLong(7, request.updatedById());
			statement.setLong(8, noteId);

			try (var resultSet = statement.executeQuery()) {
				return resultSet.next()
						? Optional.of(mapNote(resultSet))
						: Optional.empty();
			}
		}
	}

	public boolean delete(Connection connection, long noteId)
			throws SQLException {
		String sql = "DELETE FROM notes WHERE id = ?";

		try (PreparedStatement statement = connection.prepareStatement(sql)) {
			statement.setLong(1, noteId);
			return statement.executeUpdate() == 1;
		}
	}

	private static NoteResponseDto mapNote(ResultSet result) throws SQLException {
		return new NoteResponseDto(
				result.getLong("id"),
				result.getLong("workspace_id"),
				result.getString("title"),
				result.getString("body"),
				Optional.ofNullable(result.getString("description")),
				Optional.ofNullable(result.getTimestamp("deadline")),
				DatabaseStringEnum.valueOf(Priority.class, result.getString("priority")),
				DatabaseStringEnum.valueOf(Status.class, result.getString("status")),
				result.getLong("created_by"),
				result.getTimestamp("created_at"),
				result.getLong("last_updated_by"),
				result.getTimestamp("updated_at"));
	}
}
