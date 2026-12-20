package todoapp.persistence.note;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class NoteTagsDao {

	public boolean add(
			Connection connection,
			long workspaceId,
			long noteId,
			long tagId) throws SQLException {
		String sql = """
				INSERT INTO note_tags (note_id, tag_id)
				SELECT n.id, t.id
				FROM notes n
				JOIN tags t
				  ON t.workspace_id = n.workspace_id
				WHERE n.id = ?
				  AND t.id = ?
				  AND n.workspace_id = ?
				ON CONFLICT (note_id, tag_id) DO NOTHING
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, noteId);
			statement.setLong(2, tagId);
			statement.setLong(3, workspaceId);
			return statement.executeUpdate() == 1;
		}
	}

	public boolean remove(
			Connection connection,
			long noteId,
			long tagId) throws SQLException {
		String sql = """
				DELETE FROM note_tags
				WHERE note_id = ? AND tag_id = ?
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, noteId);
			statement.setLong(2, tagId);
			return statement.executeUpdate() == 1;
		}
	}

	public List<Long> findTagIdsByNoteId(
			Connection connection,
			long noteId) throws SQLException {
		String sql = """
				SELECT tag_id
				FROM note_tags
				WHERE note_id = ?
				ORDER BY tag_id
				""";

		List<Long> tagIds = new ArrayList<>();

		try (var statement = connection.prepareStatement(sql)) {

			statement.setLong(1, noteId);

			try (var resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					tagIds.add(resultSet.getLong("tag_id"));
				}
			}
		}

		return tagIds;
	}

	public void replaceForNote(
			Connection connection,
			long workspaceId,
			long noteId,
			List<Long> requestedTagIds) throws SQLException {
		var tagIds = new LinkedHashSet<>(requestedTagIds);

		if (tagIds.isEmpty())
			return;
		String verifyNotePresenceSql = """
				SELECT 1
				FROM notes
				WHERE id = ? AND workspace_id = ?
				""";

		try (var statement = connection.prepareStatement(verifyNotePresenceSql)) {
			statement.setLong(1, noteId);
			statement.setLong(2, workspaceId);

			try (var resultSet = statement.executeQuery()) {
				if (!resultSet.next()) {
					throw new IllegalArgumentException(
							"Note does not exist in the specified workspace");
				}
			}
		}

		if (!tagIds.isEmpty()) {
			String validateTagPresenceSql = """
					SELECT COUNT(*)
					FROM tags
					WHERE workspace_id = ?
					  AND id = ANY (?::bigint[])
					""";

			try (var statement = connection.prepareStatement(validateTagPresenceSql)) {
				statement.setLong(1, workspaceId);
				statement.setArray(
						2,
						connection.createArrayOf("bigint", tagIds.toArray()));

				try (var resultSet = statement.executeQuery()) {
					resultSet.next();
					if (resultSet.getLong(1) != tagIds.size()) {
						throw new IllegalArgumentException(
								"One or more tags do not exist in the specified workspace");
					}
				}
			}
		}

		String deleteOldTagsSqlSql = "DELETE FROM note_tags WHERE note_id = ?";
		try (var statement = connection.prepareStatement(deleteOldTagsSqlSql)) {
			statement.setLong(1, noteId);
			statement.executeUpdate();
		}

		if (tagIds.isEmpty()) {
			return;
		}

		String insertNewTagsSql = """
				INSERT INTO note_tags (note_id, tag_id)
				VALUES (?, ?)
				""";

		try (var statement = connection.prepareStatement(insertNewTagsSql)) {
			for (long tagId : tagIds) {
				statement.setLong(1, noteId);
				statement.setLong(2, tagId);
				statement.addBatch();
			}
			statement.executeBatch();
		}
	}
}
