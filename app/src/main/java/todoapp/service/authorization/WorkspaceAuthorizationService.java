package todoapp.service.authorization;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import todoapp.domain.workspace.member.Role;
import todoapp.persistence.workspace.member.WorkspaceMembersDao;

public final class WorkspaceAuthorizationService {
	private final WorkspaceMembersDao workspaceMembersDao;

	public WorkspaceAuthorizationService(WorkspaceMembersDao workspaceMembersDao) {
		this.workspaceMembersDao = workspaceMembersDao;
	}

	// also returns user's role, if they are a member
	// otherwise fuck you, get an exception
	// lovely language, innit
	public Role requireMember(
			Connection connection,
			long workspaceId,
			long userId) throws SQLException, WorkspaceMembershipRequiredException {
		return roleOf(connection, workspaceId, userId);
	}

	public Role requireAtLeastEditor(
			Connection connection,
			long workspaceId,
			long userId) throws SQLException, WorkspaceAuthorizationException, WorkspaceMembershipRequiredException {
		return requireAtLeast(connection, workspaceId, userId, Role.EDITOR);
	}

	public Role requireAdminOrAbove(
			Connection connection,
			long workspaceId,
			long userId) throws SQLException, WorkspaceAuthorizationException, WorkspaceMembershipRequiredException {
		return requireAtLeast(connection, workspaceId, userId, Role.ADMIN);
	}

	public Role requireOwner(
			Connection connection,
			long workspaceId,
			long userId) throws SQLException, WorkspaceAuthorizationException, WorkspaceMembershipRequiredException {
		return requireAtLeast(connection, workspaceId, userId, Role.OWNER);
	}

	public void requireCanRenameWorkspace(
			Connection connection,
			long workspaceId,
			long actorId) throws SQLException, WorkspaceAuthorizationException, WorkspaceMembershipRequiredException {
		requireOwner(connection, workspaceId, actorId);
	}

	public void requireCanEditWorkspaceContent(
			Connection connection,
			long workspaceId,
			long actorId) throws SQLException, WorkspaceAuthorizationException, WorkspaceMembershipRequiredException {
		// Authoring/editing notes, adding/removing tags, and other
		// non-read-only workspace actions.
		requireAtLeastEditor(connection, workspaceId, actorId);
	}

	public void requireCanAssignRole(
			Connection connection,
			long workspaceId,
			long actorId,
			Role roleToAssign) throws SQLException, WorkspaceAuthorizationException, CannotAssignOwnerRoleException,
			WorkspaceMembershipRequiredException {
		var actorRole = requireAdminOrAbove(connection, workspaceId, actorId);

		if (roleToAssign == Role.OWNER) {
			throw new CannotAssignOwnerRoleException(workspaceId, actorId);
		}

		if (!canActorAssignRole(actorRole, roleToAssign)) {
			throw new WorkspaceAuthorizationException(
					workspaceId, actorId, Role.OWNER);
		}
	}

	public void requireCanChangeMemberRole(
			Connection connection,
			long workspaceId,
			long actorId,
			long targetUserId,
			Role newRole) throws SQLException, WorkspaceAuthorizationException, CannotAssignOwnerRoleException,
			WorkspaceMembershipRequiredException, CannotChangeOwnRoleException {
		if (actorId == targetUserId) {
			throw new CannotChangeOwnRoleException(actorId);
		}

		var actorRole = requireAdminOrAbove(connection, workspaceId, actorId);
		var targetRole = roleOf(connection, workspaceId, targetUserId);

		if (newRole == Role.OWNER) {
			throw new CannotAssignOwnerRoleException(workspaceId, actorId);
		}

		if (targetRole == Role.OWNER) {
			// The sole owner's role cannot be changed.
			throw new WorkspaceAuthorizationException(
					workspaceId, actorId, Role.OWNER);
		}

		boolean allowed = switch (actorRole) {
			case OWNER -> true; // Any non-owner role to any non-owner role.
			case ADMIN ->
				actorId != targetUserId
						&& isReadOnlyOrEditor(targetRole)
						&& isReadOnlyOrEditor(newRole);
			case READ_ONLY, EDITOR -> false; // Already rejected above.
		};

		if (!allowed) {
			// An owner is required to modify an admin's role or to make
			// a role change outside an admin's allowed READ_ONLY/EDITOR range.
			throw new WorkspaceAuthorizationException(
					workspaceId, actorId, Role.OWNER);
		}
	}

	public void requireCanRemoveMember(
			Connection connection,
			long workspaceId,
			long actorId,
			long targetUserId)
			throws SQLException, WorkspaceMembershipRequiredException, WorkspaceAuthorizationException {
		Role actorRole = roleOf(connection, workspaceId, actorId);
		Role targetRole = roleOf(connection, workspaceId, targetUserId);

		if (targetRole == Role.OWNER) {
			throw new WorkspaceAuthorizationException(
					workspaceId, actorId, Role.OWNER);
		}

		switch (actorRole) {
			case OWNER:
				// The owner may remove any non-owner member.
				return;

			case ADMIN:
				// Removing oneself is treated as leaving the workspace.
				if (actorId == targetUserId
						|| targetRole == Role.READ_ONLY
						|| targetRole == Role.EDITOR) {
					return;
				}

				// An admin cannot remove another admin.
				throw new WorkspaceAuthorizationException(
						workspaceId, actorId, Role.OWNER);

			case READ_ONLY:
			case EDITOR:
				throw new WorkspaceAuthorizationException(
						workspaceId, actorId, Role.ADMIN);
		}
	}

	public List<Role> getAssignableRolesToUser(
			Connection connection,
			long workspaceId,
			long actorId,
			long targetUserId)
			throws SQLException, WorkspaceMembershipRequiredException {
		Role actorRole = roleOf(connection, workspaceId, actorId);

		// Self-role changes are not allowed.
		if (actorId == targetUserId) {
			return List.of();
		}

		Role targetRole = roleOf(connection, workspaceId, targetUserId);

		// The existing owner cannot be demoted or replaced.
		if (targetRole == Role.OWNER) {
			return List.of();
		}

		return getRolesAssignableByActorToTarget(actorRole, targetRole);
	}

	public Map<Long, List<Role>> getAssignableRolesForAllMembers(
			Connection connection,
			long workspaceId,
			long actorId) throws SQLException, WorkspaceMembershipRequiredException {
		Map<Long, Role> roles = workspaceMembersDao.getAllUserRoles(connection, workspaceId);

		var actorRole = roles.get(actorId);
		if (actorRole == null) {
			throw new WorkspaceMembershipRequiredException(actorId, workspaceId);
		}

		var result = new HashMap<Long, List<Role>>();
		for (var kvp : roles.entrySet()) {
			long targetId = kvp.getKey();
			Role targetRole = kvp.getValue();
			if (actorId == targetId) {
				result.put(targetId, List.of());
			} else {
				result.put(targetId, getRolesAssignableByActorToTarget(actorRole, targetRole));
			}
		}
		return result;
	}

	public static boolean canActorAssignRole(Role actorRole, Role roleToAssign) {
		if (roleToAssign == Role.OWNER) {
			return false;
		}

		return switch (actorRole) {
			case OWNER -> true; // May assign READ_ONLY, EDITOR, or ADMIN.
			case ADMIN -> roleToAssign == Role.READ_ONLY || roleToAssign == Role.EDITOR;
			case READ_ONLY, EDITOR -> false;
		};

	}

	public static List<Role> getRolesAssignableByActorToTarget(Role actorRole, Role targetRole) {
		return switch (actorRole) {
			case OWNER -> {
				if (targetRole == Role.OWNER) {
					yield List.of();
				}
				yield List.of(Role.READ_ONLY, Role.EDITOR, Role.ADMIN);
			}
			case ADMIN -> {
				if (targetRole == Role.ADMIN) {
					yield List.of();
				}
				yield List.of(Role.READ_ONLY, Role.EDITOR);
			}
			case READ_ONLY, EDITOR -> List.of();
		};
	}

	private Role requireAtLeast(
			Connection connection,
			long workspaceId,
			long userId,
			Role minimumRole)
			throws SQLException, WorkspaceAuthorizationException, WorkspaceMembershipRequiredException {
		Role actualRole = roleOf(connection, workspaceId, userId);

		if (!hasAtLeast(actualRole, minimumRole)) {
			throw new WorkspaceAuthorizationException(
					workspaceId, userId, minimumRole);
		}

		return actualRole;
	}

	private Role roleOf(
			Connection connection,
			long workspaceId,
			long userId) throws WorkspaceMembershipRequiredException, SQLException {
		return workspaceMembersDao
				.getUserRole(connection, workspaceId, userId)
				.orElseThrow(() -> new WorkspaceMembershipRequiredException(userId, workspaceId));
	}

	private static boolean hasAtLeast(Role actual, Role minimum) {
		return switch (minimum) {
			case READ_ONLY -> true;
			case EDITOR -> actual == Role.EDITOR
					|| actual == Role.ADMIN
					|| actual == Role.OWNER;
			case ADMIN -> actual == Role.ADMIN || actual == Role.OWNER;
			case OWNER -> actual == Role.OWNER;
		};
	}

	private static boolean isReadOnlyOrEditor(Role role) {
		return role == Role.READ_ONLY || role == Role.EDITOR;
	}
}
