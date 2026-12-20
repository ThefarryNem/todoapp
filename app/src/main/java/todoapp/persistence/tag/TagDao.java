package todoapp.persistence.tag;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class TagDao {
	public TagEntity create(
			Connection connection,
			long workspaceId,
			TagData.Create data)
			throws SQLException {
		String sql = """
				INSERT INTO tags (workspace_id, tag_name)
				VALUES (?, ?)
				ON CONFLICT (workspace_id, tag_name)
				DO UPDATE SET tag_name = EXCLUDED.tag_name
				RETURNING id, workspace_id, tag_name
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);
			statement.setString(2, data.tagName().value());

			try (var resultSet = statement.executeQuery()) {
				if (!resultSet.next()) {
					throw new SQLException("Creating tag returned no row");
				}
				return map(resultSet);
			}
		}
	}

	public Optional<TagEntity> findById(
			Connection connection,
			long tagId)
			throws SQLException {
		String sql = """
				SELECT id, workspace_id, tag_name
				FROM tags
				WHERE id = ?
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, tagId);

			try (var resultSet = statement.executeQuery()) {
				return resultSet.next()
						? Optional.of(map(resultSet))
						: Optional.empty();
			}
		}
	}

	public List<TagEntity> findByWorkspaceId(
			Connection connection,
			long workspaceId)
			throws SQLException {
		String sql = """
				SELECT id, workspace_id, tag_name
				FROM tags
				WHERE workspace_id = ?
				ORDER BY tag_name, id
				""";

		var tags = new ArrayList<TagEntity>();

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);

			try (var resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					tags.add(map(resultSet));
				}
			}
		}
		return tags;
	}

	public List<TagEntity> findByNoteId(
			Connection connection,
			long noteId)
			throws SQLException {
		String sql = """
				SELECT t.id, t.workspace_id, t.tag_name
				FROM tags t
				JOIN note_tags nt ON nt.tag_id = t.id
				WHERE nt.note_id = ?
				ORDER BY t.tag_name, t.id
				""";

		List<TagEntity> tags = new ArrayList<>();

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, noteId);

			try (var resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					tags.add(map(resultSet));
				}
			}
		}
		return tags;
	}

	public boolean delete(
			Connection connection,
			long workspaceId,
			long tagId)
			throws SQLException {
		String sql = "DELETE FROM tags WHERE id = ? AND workspace_id = ?";

		try (PreparedStatement statement = connection.prepareStatement(sql)) {
			statement.setLong(1, tagId);
			statement.setLong(2, workspaceId);
			return statement.executeUpdate() == 1;
		}
	}

	private static TagEntity map(ResultSet result) throws SQLException {
		return new TagEntity(
				result.getLong("id"),
				result.getLong("workspace_id"),
				result.getString("tag_name"));
	}
}
