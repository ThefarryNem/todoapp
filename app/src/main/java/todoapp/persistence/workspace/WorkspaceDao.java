package todoapp.persistence.workspace;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import todoapp.persistence.SQLState;

public final class WorkspaceDao {
	public WorkspaceEntity create(
			Connection connection,
			WorkspaceData.Create data)
			throws SQLException, DuplicateWorkspaceException {
		String sql = """
				INSERT INTO workspaces (workspace_name, owner_id)
				VALUES (?, ?)
				RETURNING id, workspace_name, owner_id, created_at
				""";

		try (PreparedStatement statement = connection.prepareStatement(sql)) {
			statement.setString(1, data.workspaceName().value());
			statement.setLong(2, data.actorId());

			try (ResultSet result = statement.executeQuery()) {
				if (!result.next()) {
					throw new SQLException("Creating workspace returned no row");
				}
				return map(result);
			} catch (SQLException e) {
				if (SQLState.DUPLICATE_KEY.equals(e.getSQLState())) {
					throw new DuplicateWorkspaceException(
							data.actorId(),
							data.workspaceName().value(),
							"User tried to create a workspace with a non-unique name",
							e);
				}
				throw e;
			}
		}
	}

	public Optional<WorkspaceEntity> findById(Connection connection, long id)
			throws SQLException {
		String sql = """
				SELECT id, workspace_name, owner_id, created_at
				FROM workspaces
				WHERE id = ?
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, id);

			try (var resultSet = statement.executeQuery()) {
				return resultSet.next()
						? Optional.of(map(resultSet))
						: Optional.empty();
			}
		}
	}

	public Optional<WorkspaceEntity> findByName(Connection connection, long ownerId, String workspaceName)
			throws SQLException {
		String sql = """
				SELECT id, workspace_name, owner_id, created_at
				FROM workspaces
				WHERE workspace_name = ? AND owner_id = ?
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setString(1, workspaceName);
			statement.setLong(2, ownerId);

			try (var resultSet = statement.executeQuery()) {
				return resultSet.next()
						? Optional.of(map(resultSet))
						: Optional.empty();
			}
		}
	}

	public List<WorkspaceEntity> findForUser(Connection connection, long userId)
			throws SQLException {
		String sql = """
				SELECT w.id, w.workspace_name, w.owner_id, w.created_at
				FROM workspaces w
				JOIN workspace_members wm ON wm.workspace_id = w.id
				WHERE wm.user_id = ?
				ORDER BY w.workspace_name, w.id
				""";

		List<WorkspaceEntity> workspaces = new ArrayList<>();

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, userId);

			try (var resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					workspaces.add(map(resultSet));
				}
			}
		}

		return workspaces;
	}

	public Optional<WorkspaceEntity> updateName(Connection connection, long id, WorkspaceData.Update data)
			throws SQLException {
		String sql = """
				UPDATE workspaces
				SET workspace_name = ?
				WHERE id = ?
				RETURNING id, workspace_name, owner_id, created_at
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setString(1, data.workspaceName().value());
			statement.setLong(2, id);

			try (var resultSet = statement.executeQuery()) {
				return resultSet.next()
						? Optional.of(map(resultSet))
						: Optional.empty();
			}
		}
	}

	public boolean delete(Connection connection, long id) throws SQLException {
		String sql = "DELETE FROM workspaces WHERE id = ?";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, id);
			return statement.executeUpdate() == 1;
		}
	}

	private static WorkspaceEntity map(ResultSet result) throws SQLException {
		return new WorkspaceEntity(
				result.getLong("id"),
				result.getString("workspace_name"),
				result.getLong("owner_id"),
				result.getObject("created_at", java.time.OffsetDateTime.class).toInstant());
	}
}
