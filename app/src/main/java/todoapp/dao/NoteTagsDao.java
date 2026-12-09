package todoapp.dao;

import todoapp.pool.ConnectionPool;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class NoteTagsDao {
	private final ConnectionPool connectionPool;
	private final int timeoutMs;

	public NoteTagsDao(ConnectionPool connectionPool, int timeoutMs) {
		this.connectionPool = connectionPool;
		this.timeoutMs = timeoutMs;
	}

	/**
	 * Adds a link only when the note and tag belong to the supplied workspace.
	 * Returns false if that relationship does not match or the link already exists.
	 */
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

		try (PreparedStatement statement = connection.prepareStatement(sql)) {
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

		try (PreparedStatement statement = connection.prepareStatement(sql)) {
			statement.setLong(1, noteId);
			statement.setLong(2, tagId);
			return statement.executeUpdate() == 1;
		}
	}

	public List<Long> findTagIdsByNoteId(long noteId) throws SQLException, InterruptedException {
		String sql = """
				SELECT tag_id
				FROM note_tags
				WHERE note_id = ?
				ORDER BY tag_id
				""";

		List<Long> tagIds = new ArrayList<>();

		try (var connection = connectionPool.getConnection(timeoutMs);
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setLong(1, noteId);

			try (ResultSet result = statement.executeQuery()) {
				while (result.next()) {
					tagIds.add(result.getLong("tag_id"));
				}
			}
		}

		return tagIds;
	}

	/**
	 * Replaces all tag links for a note. The note and every supplied tag must
	 * belong to workspaceId. An empty list removes all links.
	 *
	 * Call this inside a service-managed transaction.
	 */
	public void replaceForNote(
			Connection connection,
			long workspaceId,
			long noteId,
			List<Long> requestedTagIds) throws SQLException {
		var tagIds = new LinkedHashSet<>(requestedTagIds);

		// Verify the note belongs to this workspace.
		String noteSql = """
				SELECT 1
				FROM notes
				WHERE id = ? AND workspace_id = ?
				""";

		try (PreparedStatement statement = connection.prepareStatement(noteSql)) {
			statement.setLong(1, noteId);
			statement.setLong(2, workspaceId);

			try (ResultSet result = statement.executeQuery()) {
				if (!result.next()) {
					throw new IllegalArgumentException(
							"Note does not exist in the specified workspace");
				}
			}
		}

		// Validate all tags before deleting any existing links.
		if (!tagIds.isEmpty()) {
			String tagSql = """
					SELECT COUNT(*)
					FROM tags
					WHERE workspace_id = ?
					  AND id = ANY (?::bigint[])
					""";

			try (PreparedStatement statement = connection.prepareStatement(tagSql)) {
				statement.setLong(1, workspaceId);
				statement.setArray(
						2,
						connection.createArrayOf("bigint", tagIds.toArray()));

				try (ResultSet result = statement.executeQuery()) {
					result.next();
					if (result.getLong(1) != tagIds.size()) {
						throw new IllegalArgumentException(
								"One or more tags do not exist in the specified workspace");
					}
				}
			}
		}

		String deleteSql = "DELETE FROM note_tags WHERE note_id = ?";
		try (PreparedStatement statement = connection.prepareStatement(deleteSql)) {
			statement.setLong(1, noteId);
			statement.executeUpdate();
		}

		if (tagIds.isEmpty()) {
			return;
		}

		String insertSql = """
				INSERT INTO note_tags (note_id, tag_id)
				VALUES (?, ?)
				""";

		try (PreparedStatement statement = connection.prepareStatement(insertSql)) {
			for (Long tagId : tagIds) {
				statement.setLong(1, noteId);
				statement.setLong(2, tagId);
				statement.addBatch();
			}
			statement.executeBatch();
		}
	}
}
