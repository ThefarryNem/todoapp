package todoapp.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import todoapp.Dtos.Workspaces.AddWorkspaceMemberRequestDto;
import todoapp.Dtos.Workspaces.CreateWorkspaceRequestDto;
import todoapp.Dtos.Workspaces.Role;
import todoapp.Dtos.Workspaces.WorkspaceMemberResponseDto;
import todoapp.Dtos.Workspaces.WorkspaceResponseDto;
import todoapp.dao.DuplicateWorkspaceException;
import todoapp.dao.WorkspaceDao;
import todoapp.dao.WorkspaceMembersDao;
import todoapp.pool.ConnectionPool;

public final class WorkspaceService {
	private final ConnectionPool pool;

	private final WorkspaceDao workspaceDao;
	private final WorkspaceMembersDao workspaceMembersDao;

	public WorkspaceService(
			ConnectionPool pool,
			WorkspaceDao workspaceDao,
			WorkspaceMembersDao workspaceMembersDao) {
		this.pool = pool;
		this.workspaceDao = workspaceDao;
		this.workspaceMembersDao = workspaceMembersDao;
	}

	public WorkspaceResponseDto createWorkspace(
			CreateWorkspaceRequestDto request,
			long creatorUserId) throws SQLException, InterruptedException, DuplicateWorkspaceException {
		try (var connection = pool.getConnection()) {
			connection.setAutoCommit(false);

			try {
				WorkspaceResponseDto workspace = workspaceDao.create(connection, request, creatorUserId);

				workspaceMembersDao.addUserToWorkspace(
						connection,
						workspace.id(),
						creatorUserId,
						Role.admin);

				connection.commit();
				return workspace;
			} catch (SQLException | RuntimeException e) {
				rollbackQuietly(connection, e);
				throw e;
			}
		}
	}

	// Only admins may add members. New members can be 'read_only' or 'editor'.
	public void addMember(
			AddWorkspaceMemberRequestDto addMemberDto,
			long requestingUserId) throws SQLException, InterruptedException {

		try (var connection = pool.getConnection()) {
			connection.setAutoCommit(false);

			try {
				throwIfNotAdmin(connection, addMemberDto.workspaceId(), addMemberDto.userId());
				workspaceMembersDao.addUserToWorkspace(connection, addMemberDto.workspaceId(), addMemberDto.userId(),
						addMemberDto.memberRole());
				connection.commit();
			} catch (SQLException | RuntimeException e) {
				rollbackQuietly(connection, e);
				throw e;
			}
		}
	}

	// Only admins may change a member's role.
	public void changeMemberRole(
			long workspaceId,
			long requestingUserId,
			long targetUserId,
			Role newRole) throws SQLException, InterruptedException {

		throwIfRoleCantBeAssigned(newRole);

		if (targetUserId == requestingUserId)
			throw new IllegalArgumentException("User #" + requestingUserId + " tried changing their own role.");

		try (var connection = pool.getConnection()) {
			connection.setAutoCommit(false);

			try {
				throwIfNotAdmin(connection, workspaceId, requestingUserId);

				boolean updated = workspaceMembersDao.updateRole(
						connection, workspaceId, targetUserId, newRole);
				if (!updated) {
					throw new IllegalStateException(
							"User " + targetUserId + " is not a member of workspace " + workspaceId);
				}

				connection.commit();
			} catch (SQLException | RuntimeException e) {
				rollbackQuietly(connection, e);
				throw e;
			}
		}
	}

	// Only admins may remove members.
	public void removeMember(
			long workspaceId,
			long requestingUserId,
			long targetUserId) throws SQLException, InterruptedException {

		try (var connection = pool.getConnection()) {
			connection.setAutoCommit(false);

			try {
				throwIfNotAdmin(connection, workspaceId, requestingUserId);

				boolean deleted = workspaceMembersDao.removeUserFromWorkspace(
						connection, workspaceId, targetUserId);
				if (!deleted) {
					throw new IllegalStateException(
							"User " + targetUserId + " is not a member of workspace " + workspaceId);
				}

				connection.commit();
			} catch (SQLException | RuntimeException e) {
				rollbackQuietly(connection, e);
				throw e;
			}
		}
	}

	public List<WorkspaceResponseDto> listWorkspacesForUser(long userId) throws SQLException, InterruptedException {
		return workspaceDao.findForUser(userId);
	}

	// Any member of the workspace may list its members.
	public List<WorkspaceMemberResponseDto> listMembers(
			long workspaceId,
			long requestingUserId) throws SQLException, InterruptedException {

		try (var connection = pool.getConnection()) {
			boolean isMember = workspaceMembersDao.getUserRole(connection, workspaceId, requestingUserId)
					.isPresent();
			if (!isMember) {
				throw new SecurityException(
						"User " + requestingUserId + " is not a member of workspace " + workspaceId);
			}
		}

		return workspaceMembersDao.getAllUsersInWorkspace(workspaceId);
	}

	private void throwIfNotAdmin(Connection connection, long workspaceId, long userId)
			throws SQLException {
		Role role = workspaceMembersDao.getUserRole(connection, workspaceId, userId)
				.orElseThrow(() -> new SecurityException(
						"User " + userId + " is not a member of workspace " + workspaceId));

		if (Role.admin != role) {
			throw new SecurityException(
					"User " + userId + " is not an admin of workspace " + workspaceId);
		}
	}

	private static void throwIfRoleCantBeAssigned(Role role) {
		if (Role.admin == role) {
			throw new IllegalArgumentException(
					"New members may only be '" + Role.read_only + "' or '" + Role.editor + "'");
		}
	}

	private static void rollbackQuietly(Connection connection, Exception cause) {
		try {
			connection.rollback();
		} catch (SQLException rollbackError) {
			cause.addSuppressed(rollbackError);
		}
	}
}
