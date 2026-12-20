package todoapp.persistence.workspace.member;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import todoapp.domain.workspace.member.Role;

public final class WorkspaceMembersDao {
	public void addUserToWorkspace(
			Connection connection,
			long workspaceId,
			WorkspaceMembersData.AddUser data) throws SQLException {
		String sql = """
				INSERT INTO workspace_members (workspace_id, user_id, user_role)
				VALUES (?, ?, ?)
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);
			statement.setLong(2, data.userId());
			statement.setString(3, RoleMapper.toDatabaseValue(data.role()));
			statement.executeUpdate();
		}
	}

	public List<WorkspaceMemberEntity> getAllUsersInWorkspace(
			Connection connection,
			long workspaceId)
			throws SQLException {
		String sql = """
				SELECT wm.workspace_id, wm.user_id, u.email, wm.user_role, wm.joined_at
				FROM workspace_members wm
				JOIN users u ON u.id = wm.user_id
				WHERE wm.workspace_id = ?
				ORDER BY u.email
				""";

		var members = new ArrayList<WorkspaceMemberEntity>();

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);

			try (var resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					members.add(map(resultSet));
				}
			}
		}

		return members;
	}

	public Optional<WorkspaceMemberEntity> findUserInWorkspace(
			Connection connection,
			long workspaceId,
			long userId) throws SQLException {
		String sql = """
				SELECT wm.workspace_id, wm.user_id, u.email, wm.user_role, wm.joined_at
				FROM workspace_members wm
				JOIN users u ON u.id = wm.user_id
				WHERE wm.workspace_id = ? AND wm.user_id = ?
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);
			statement.setLong(2, userId);

			try (var resultSet = statement.executeQuery()) {
				return resultSet.next()
						? Optional.of(map(resultSet))
						: Optional.empty();
			}
		}
	}

	public boolean isMember(
			Connection connection,
			long workspaceId,
			long userId)
			throws SQLException {
		String sql = """
				SELECT wm.workspace_id, wm.user_id
				FROM workspace_members wm
				JOIN users u ON u.id = wm.user_id
				WHERE wm.workspace_id = ? AND wm.user_id = ?
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);
			statement.setLong(2, userId);
			return statement.executeUpdate() == 1;
		}
	}

	public Optional<Role> getUserRole(
			Connection connection,
			long workspaceId,
			long userId) throws SQLException {
		String sql = """
				SELECT user_role
				FROM workspace_members
				WHERE workspace_id = ? AND user_id = ?
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);
			statement.setLong(2, userId);

			try (var resultSet = statement.executeQuery()) {
				return resultSet.next()
						? Optional.of(RoleMapper.fromDatabaseValue(resultSet.getString("user_role")))
						: Optional.empty();
			}
		}
	}

	public boolean updateRole(
			Connection connection,
			long workspaceId,
			long userId,
			WorkspaceMembersData.UpdateRole data) throws SQLException {
		String sql = """
				UPDATE workspace_members
				SET user_role = ?
				WHERE workspace_id = ? AND user_id = ?
				""";

		try (PreparedStatement statement = connection.prepareStatement(sql)) {
			statement.setString(1, RoleMapper.toDatabaseValue(data.role()));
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

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);
			statement.setLong(2, userId);
			return statement.executeUpdate() == 1;
		}
	}

	public Map<Long, Role> getAllUserRoles(
			Connection connection,
			long workspaceId)
			throws SQLException {
		String sql = """
				SELECT user_id, user_role
				FROM workspace_members
				WHERE workspace_id = ?
				""";
		var roles = new HashMap<Long, Role>();
		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, workspaceId);
			try (var resultSet = statement.executeQuery()) {
				while (resultSet.next()) {
					roles.put(
							resultSet.getLong("user_id"),
							RoleMapper.fromDatabaseValue(resultSet.getString("user_role")));
				}
			}
		}
		return roles;
	}

	private static WorkspaceMemberEntity map(ResultSet result) throws SQLException {
		return new WorkspaceMemberEntity(
				result.getLong("workspace_id"),
				result.getLong("user_id"),
				result.getString("email"),
				RoleMapper.fromDatabaseValue(result.getString("user_role")),
				result.getObject("joined_at", OffsetDateTime.class).toInstant());
	}
}
