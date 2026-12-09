package todoapp.dao;

import todoapp.Dtos;
import todoapp.Dtos.Workspaces.WorkspaceMemberResponseDto;
import todoapp.Dtos.Workspaces.Role;
import todoapp.pool.ConnectionPool;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class WorkspaceMembersDao {
	private final ConnectionPool connectionPool;
	private final int timeoutMs;

	public WorkspaceMembersDao(ConnectionPool connectionPool, int timeoutMs) {
		this.connectionPool = connectionPool;
		this.timeoutMs = timeoutMs;
	}

	// Use inside a transaction, such as creating a workspace and its admin.
	public void addUserToWorkspace(
			Connection connection,
			long workspaceId,
			long userId,
			Role memberRole) throws SQLException {
		String sql = """
				INSERT INTO workspace_members (workspace_id, user_id, role)
				VALUES (?, ?, ?)
				""";

		try (PreparedStatement statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);
			statement.setLong(2, userId);
			statement.setString(3, memberRole.toString());
			statement.executeUpdate();
		}
	}

	public List<WorkspaceMemberResponseDto> getAllUsersInWorkspace(
			long workspaceId) throws SQLException, InterruptedException {
		String sql = """
				SELECT wm.workspace_id, wm.user_id, u.email, wm.role, wm.joined_at
				FROM workspace_members wm
				JOIN users u ON u.id = wm.user_id
				WHERE wm.workspace_id = ?
				ORDER BY u.email
				""";

		var members = new ArrayList<WorkspaceMemberResponseDto>();

		try (var connection = connectionPool.getConnection(timeoutMs);
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setLong(1, workspaceId);

			try (ResultSet result = statement.executeQuery()) {
				while (result.next()) {
					members.add(mapMember(result));
				}
			}
		}

		return members;
	}

	public Optional<WorkspaceMemberResponseDto> findUserInWorkspace(
			long workspaceId,
			long userId) throws SQLException, InterruptedException {
		String sql = """
				SELECT wm.workspace_id, wm.user_id, u.email, wm.role, wm.joined_at
				FROM workspace_members wm
				JOIN users u ON u.id = wm.user_id
				WHERE wm.workspace_id = ? AND wm.user_id = ?
				""";

		try (var connection = connectionPool.getConnection(timeoutMs);
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setLong(1, workspaceId);
			statement.setLong(2, userId);

			try (ResultSet result = statement.executeQuery()) {
				return result.next()
						? Optional.of(mapMember(result))
						: Optional.empty();
			}
		}
	}

	public Optional<Role> getUserRole(
			Connection connection,
			long workspaceId,
			long userId) throws SQLException {
		String sql = """
				SELECT role
				FROM workspace_members
				WHERE workspace_id = ? AND user_id = ?
				""";

		try (PreparedStatement statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);
			statement.setLong(2, userId);

			try (ResultSet result = statement.executeQuery()) {
				return result.next()
						? Optional.of(Role.valueOf(result.getString("role")))
						: Optional.empty();
			}
		}
	}

	public boolean updateRole(
			Connection connection,
			long workspaceId,
			long userId,
			Role memberRole) throws SQLException {
		String sql = """
				UPDATE workspace_members
				SET role = ?
				WHERE workspace_id = ? AND user_id = ?
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setString(1, memberRole.name());
			statement.setLong(2, workspaceId);
			statement.setLong(3, userId);
			return statement.executeUpdate() == 1;
		}
	}

	public boolean removeUserFromWorkspace(
			Connection connection,
			long workspaceId,
			long userId) throws SQLException {
		String sql = """
				DELETE FROM workspace_members
				WHERE workspace_id = ? AND user_id = ?
				""";

		try (PreparedStatement statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);
			statement.setLong(2, userId);
			return statement.executeUpdate() == 1;
		}
	}

	private static WorkspaceMemberResponseDto mapMember(ResultSet result)
			throws SQLException, IllegalArgumentException {
		var role = Dtos.Workspaces.Role.valueOf(result.getString("role"));
		return new WorkspaceMemberResponseDto(
				result.getLong("workspace_id"),
				result.getLong("user_id"),
				result.getString("email"),
				role,
				result.getTimestamp("joined_at"));
	}
}
