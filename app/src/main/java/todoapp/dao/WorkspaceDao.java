package todoapp.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import todoapp.Dtos.Workspaces.CreateWorkspaceRequestDto;
import todoapp.Dtos.Workspaces.UpdateWorkspaceRequestDto;
import todoapp.Dtos.Workspaces.WorkspaceResponseDto;
import todoapp.pool.ConnectionPool;

public final class WorkspaceDao {
	private final ConnectionPool pool;

	public WorkspaceDao(ConnectionPool pool) {
		this.pool = pool;
	}

	public WorkspaceResponseDto create(
			Connection connection,
			CreateWorkspaceRequestDto request,
			long createdByUserId) throws SQLException, InterruptedException, DuplicateWorkspaceException {
		String sql = """
				INSERT INTO workspaces (name, created_by)
				VALUES (?, ?)
				RETURNING id, name, created_by, created_at
				""";

		try (PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setString(1, request.workspaceName());
			statement.setLong(2, createdByUserId);

			try (ResultSet result = statement.executeQuery()) {
				if (!result.next()) {
					throw new SQLException("Creating workspace returned no row");
				}
				return mapWorkspace(result);
			} catch (SQLException e) {
				if ("23505".equals(e.getSQLState())) {
					throw new DuplicateWorkspaceException(createdByUserId, request.workspaceName(),
							"User tried to create a workspace with a non-unique name", e);
				}
				throw e;
			}
		}
	}

	public Optional<WorkspaceResponseDto> findById(long id)
			throws SQLException, InterruptedException {
		String sql = """
				SELECT id, name, created_by, created_at
				FROM workspaces
				WHERE id = ?
				""";

		try (var connection = pool.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setLong(1, id);

			try (ResultSet result = statement.executeQuery()) {
				return result.next()
						? Optional.of(mapWorkspace(result))
						: Optional.empty();
			}
		}
	}

	public List<WorkspaceResponseDto> findForUser(long userId)
			throws SQLException, InterruptedException {
		String sql = """
				SELECT w.id, w.name, w.created_by, w.created_at
				FROM workspaces w
				JOIN workspace_members wm
				  ON wm.workspace_id = w.id
				WHERE wm.user_id = ?
				ORDER BY w.name, w.id
				""";

		List<WorkspaceResponseDto> workspaces = new ArrayList<>();

		try (var connection = pool.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setLong(1, userId);

			try (ResultSet result = statement.executeQuery()) {
				while (result.next()) {
					workspaces.add(mapWorkspace(result));
				}
			}
		}

		return workspaces;
	}

	public Optional<WorkspaceResponseDto> updateName(
			long id,
			UpdateWorkspaceRequestDto request) throws SQLException, InterruptedException {
		String sql = """
				UPDATE workspaces
				SET name = ?
				WHERE id = ?
				RETURNING id, name, created_by, created_at
				""";

		try (var connection = pool.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setString(1, request.workspaceName());
			statement.setLong(2, id);

			try (ResultSet result = statement.executeQuery()) {
				return result.next()
						? Optional.of(mapWorkspace(result))
						: Optional.empty();
			}
		}
	}

	public boolean delete(long id) throws SQLException, InterruptedException {
		String sql = "DELETE FROM workspaces WHERE id = ?";

		try (var connection = pool.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setLong(1, id);
			return statement.executeUpdate() == 1;
		}
	}

	private static WorkspaceResponseDto mapWorkspace(ResultSet result)
			throws SQLException {
		long createdByValue = result.getLong("created_by");
		Long createdBy = result.wasNull() ? null : createdByValue;

		return new WorkspaceResponseDto(
				result.getLong("id"),
				result.getString("name"),
				createdBy,
				result.getTimestamp("created_at"));
	}
}
