package todoapp.dao;

import todoapp.pool.ConnectionPool;
import todoapp.Dtos.Tags.CreateTagRequestDto;
import todoapp.Dtos.Tags.TagResponseDto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class TagDao {
	private final ConnectionPool connectionPool;
	private final int connectionTimeoutMs;

	public TagDao(ConnectionPool connectionPool, int timeoutMs) {
		this.connectionPool = connectionPool;
		this.connectionTimeoutMs = timeoutMs;
	}

	/**
	 * Creates a tag, or returns the existing tag if that name already exists
	 * in the workspace. Pass the transaction's connection from the service.
	 */
	public TagResponseDto create(
			Connection connection,
			CreateTagRequestDto request) throws SQLException {
		String sql = """
				INSERT INTO tags (workspace_id, tag_name)
				VALUES (?, ?)
				ON CONFLICT (workspace_id, tag_name)
				DO UPDATE SET name = EXCLUDED.name
				RETURNING id, workspace_id, name
				""";

		try (PreparedStatement statement = connection.prepareStatement(sql)) {
			statement.setLong(1, request.workspaceId());
			statement.setString(2, request.tagName());

			try (ResultSet result = statement.executeQuery()) {
				if (!result.next()) {
					throw new SQLException("Creating tag returned no row");
				}
				return mapTag(result);
			}
		}
	}

	public Optional<TagResponseDto> findById(
			long tagId)
			throws SQLException, InterruptedException {
		String sql = """
				SELECT id, workspace_id, tag_name
				FROM tags
				WHERE id = ?
				""";

		try (var connection = connectionPool.getConnection(connectionTimeoutMs);
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setLong(1, tagId);

			try (ResultSet result = statement.executeQuery()) {
				return result.next()
						? Optional.of(mapTag(result))
						: Optional.empty();
			}
		}
	}

	public List<TagResponseDto> findByWorkspaceId(long workspaceId)
			throws SQLException, InterruptedException {
		String sql = """
				SELECT id, workspace_id, tag_name
				FROM tags
				WHERE workspace_id = ?
				ORDER BY name, id
				""";

		List<TagResponseDto> tags = new ArrayList<>();

		try (var connection = connectionPool.getConnection(connectionTimeoutMs);
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setLong(1, workspaceId);

			try (ResultSet result = statement.executeQuery()) {
				while (result.next()) {
					tags.add(mapTag(result));
				}
			}
		}

		return tags;
	}

	public List<TagResponseDto> findByNoteId(long noteId)
			throws SQLException, InterruptedException {
		String sql = """
				SELECT t.id, t.workspace_id, t.tag_name
				FROM tags t
				JOIN note_tags nt ON nt.tag_id = t.id
				WHERE nt.note_id = ?
				ORDER BY t.tag_name, t.id
				""";

		List<TagResponseDto> tags = new ArrayList<>();

		try (var connection = connectionPool.getConnection(connectionTimeoutMs);
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setLong(1, noteId);

			try (ResultSet result = statement.executeQuery()) {
				while (result.next()) {
					tags.add(mapTag(result));
				}
			}
		}

		return tags;
	}

	public boolean deleteTag(Connection connection, long workspaceId, long tagId)
			throws SQLException {
		String sql = "DELETE FROM tags WHERE id = ? AND workspace_id = ?";

		try (PreparedStatement statement = connection.prepareStatement(sql)) {
			statement.setLong(1, tagId);
			statement.setLong(2, workspaceId);
			return statement.executeUpdate() == 1;
		}
	}

	private static TagResponseDto mapTag(ResultSet result)
			throws SQLException {
		return new TagResponseDto(
				result.getLong("id"),
				result.getLong("workspace_id"),
				result.getString("tag_name"));
	}
}
