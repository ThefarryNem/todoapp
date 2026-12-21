package todoapp.service.workspace;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import todoapp.domain.workspace.BadWorkspaceNameException;
import todoapp.domain.workspace.Workspace;
import todoapp.domain.workspace.WorkspaceName;
import todoapp.domain.workspace.member.Role;
import todoapp.domain.workspace.member.WorkspaceMember;
import todoapp.persistence.transaction.TransactionException;
import todoapp.persistence.transaction.TransactionManager;
import todoapp.persistence.workspace.DuplicateWorkspaceException;
import todoapp.persistence.workspace.WorkspaceDao;
import todoapp.persistence.workspace.WorkspaceData;
import todoapp.persistence.workspace.WorkspaceEntity;
import todoapp.persistence.workspace.member.UserAlreadyMemberException;
import todoapp.persistence.workspace.member.WorkspaceMemberEntity;
import todoapp.persistence.workspace.member.WorkspaceMembersDao;
import todoapp.persistence.workspace.member.WorkspaceMembersData;
import todoapp.service.authorization.CannotChangeOwnRoleException;
import todoapp.service.authorization.CannotAssignOwnerRoleException;
import todoapp.service.authorization.WorkspaceAuthorizationException;
import todoapp.service.authorization.WorkspaceAuthorizationService;
import todoapp.service.authorization.WorkspaceMembershipRequiredException;

public final class WorkspaceService {
	private static final Logger LOGGER = Logger.getLogger(WorkspaceService.class.getName());

	private final TransactionManager transactionManager;
	private final WorkspaceDao workspaceDao;
	private final WorkspaceMembersDao workspaceMembersDao;
	private final WorkspaceAuthorizationService authorizationService;

	public WorkspaceService(
			TransactionManager transactionManager,
			WorkspaceDao workspaceDao,
			WorkspaceMembersDao workspaceMembersDao,
			WorkspaceAuthorizationService authorizationService) {
		this.transactionManager = transactionManager;
		this.workspaceDao = workspaceDao;
		this.workspaceMembersDao = workspaceMembersDao;
		this.authorizationService = authorizationService;
	}

	public Workspace createWorkspace(
			WorkspaceCommands.Create command,
			long actorId)
			throws DuplicateWorkspaceException,
			TransactionException {
		return transactionManager.inTransaction(connection -> {
			WorkspaceEntity entity = workspaceDao.create(
					connection,
					new WorkspaceData.Create(command.workspaceName(), actorId));

			try {

				workspaceMembersDao.addUserToWorkspace(
						connection,
						entity.id(),
						new WorkspaceMembersData.AddUser(actorId, Role.OWNER));

			} catch (UserAlreadyMemberException e) {
				throw new IllegalStateException(
						"Failed to add owner to the newly created workspace due to UserAlreadyMemberException", e);
			}
			return toDomain(entity);
		});
	}

	public Optional<Workspace> updateName(
			WorkspaceCommands.UpdateName command,
			long actorId)
			throws WorkspaceAuthorizationException, WorkspaceMembershipRequiredException, TransactionException {
		return WorkspaceMemberTransactionExecutor.inAuthorizedWorkspaceTransaction(transactionManager, connection -> {
			authorizationService.requireCanRenameWorkspace(
					connection, command.workspaceId(), actorId);

			var entityOption = workspaceDao.updateName(
					connection,
					command.workspaceId(),
					new WorkspaceData.Update(command.workspaceName()));

			if (entityOption.isEmpty()) {
				return Optional.empty();
			}

			return Optional.of(toDomain(entityOption.orElseThrow()));
		});
	}

	public Optional<Workspace> findById(long workspaceId)
			throws TransactionException {
		return transactionManager.inTransaction(connection -> {
			Optional<WorkspaceEntity> entityOption = workspaceDao.findById(connection, workspaceId);

			if (entityOption.isEmpty()) {
				return Optional.empty();
			}

			return Optional.of(toDomain(entityOption.orElseThrow()));
		});
	}

	public Optional<Workspace> findByName(long createdById, WorkspaceName name)
			throws TransactionException {
		return transactionManager.inTransaction(connection -> {
			Optional<WorkspaceEntity> entityOption = workspaceDao.findByName(
					connection, createdById, name.value());

			if (entityOption.isEmpty()) {
				return Optional.empty();
			}

			return Optional.of(toDomain(entityOption.orElseThrow()));
		});
	}

	public void addMember(
			WorkspaceCommands.AddMember command,
			long requestingUserId)
			throws WorkspaceMembershipRequiredException,
			CannotAssignOwnerRoleException, WorkspaceAuthorizationException, TransactionException,
			UserAlreadyMemberException {

		transactionManager
				.<WorkspaceMembershipRequiredException, CannotAssignOwnerRoleException, WorkspaceAuthorizationException, UserAlreadyMemberException>runInTransaction4(
						connection -> {
							authorizationService.requireCanAssignRole(
									connection,
									command.workspaceId(),
									requestingUserId,
									command.memberRole());

							workspaceMembersDao.addUserToWorkspace(
									connection,
									command.workspaceId(),
									new WorkspaceMembersData.AddUser(
											command.userId(),
											command.memberRole()));
						});
	}

	public Optional<Role> getUserRole(long workspaceId, long userId) throws TransactionException {
		return transactionManager.inTransaction(connection -> workspaceMembersDao.getUserRole(
				connection, workspaceId, userId));
	}

	public boolean updateMemberRole(
			long actorId,
			WorkspaceCommands.UpdateMemberRole command)
			throws WorkspaceMembershipRequiredException,
			CannotAssignOwnerRoleException, CannotChangeOwnRoleException, WorkspaceAuthorizationException,
			TransactionException {
		return transactionManager
				.<Boolean, WorkspaceMembershipRequiredException, CannotAssignOwnerRoleException, CannotChangeOwnRoleException, WorkspaceAuthorizationException>inTransaction4(
						connection -> {
							authorizationService.requireCanChangeMemberRole(
									connection,
									command.workspaceId(),
									actorId,
									command.userId(),
									command.memberRole());

							return workspaceMembersDao.updateRole(
									connection,
									command.workspaceId(),
									command.userId(),
									new WorkspaceMembersData.UpdateRole(command.memberRole()));
						});
	}

	public boolean removeMember(
			long workspaceId,
			long requestingUserId,
			long targetUserId)
			throws WorkspaceMembershipRequiredException,
			WorkspaceAuthorizationException, TransactionException {
		return transactionManager
				.<Boolean, WorkspaceAuthorizationException, WorkspaceMembershipRequiredException>inTransaction2(
						connection -> {
							authorizationService.requireCanRemoveMember(
									connection, workspaceId, requestingUserId, targetUserId);

							return workspaceMembersDao.removeUserFromWorkspace(
									connection, workspaceId, targetUserId);
						});
	}

	public WorkspaceListing listWorkspacesForUser(long userId) throws TransactionException {
		return transactionManager.inTransaction(connection -> {
			var workspaces = new ArrayList<Workspace>();
			int skipped = 0;

			for (var entity : workspaceDao.findForUser(connection, userId)) {
				try {
					workspaces.add(toDomain(entity));
				} catch (CorruptWorkspaceDataException e) {
					skipped++;
					LOGGER.log(
							Level.WARNING,
							"Skipping workspace with invalid name: "
									+ "workspaceId={0}, violations={1}",
							new Object[] {
									e.workspaceId(),
									e.violations()
							});
				}
			}

			return new WorkspaceListing(workspaces, skipped);
		});
	}

	public List<WorkspaceMember> listMembers(
			long workspaceId,
			long actorId)
			throws WorkspaceMembershipRequiredException, TransactionException {
		return transactionManager.inTransaction(connection -> {
			authorizationService.requireMember(
					connection, workspaceId, actorId);

			return workspaceMembersDao
					.getAllUsersInWorkspace(connection, workspaceId)
					.stream()
					.map(WorkspaceService::toDomain)
					.toList();
		});
	}

	public List<Role> getAssignableRolesToUser(
			long workspaceId,
			long actorId,
			long targetId)
			throws WorkspaceMembershipRequiredException, TransactionException {
		return transactionManager.inTransaction(connection -> authorizationService.getAssignableRolesToUser(
				connection, workspaceId, actorId, targetId));
	}

	public Map<Long, List<Role>> getAssignableRolesForAllMembers(
			long workspaceId,
			long actorId)
			throws WorkspaceMembershipRequiredException, TransactionException {
		return transactionManager.inTransaction(connection -> authorizationService.getAssignableRolesForAllMembers(
				connection, workspaceId, actorId));
	}

	private static Workspace toDomain(WorkspaceEntity entity) {
		try {
			return new Workspace(
					entity.id(),
					new WorkspaceName(entity.workspaceName()),
					entity.createdBy(),
					entity.createdAt());
		} catch (BadWorkspaceNameException e) {
			throw new CorruptWorkspaceDataException(
					entity.id(), e.violations(), e);
		}
	}

	private static WorkspaceMember toDomain(WorkspaceMemberEntity entity) {
		return new WorkspaceMember(
				entity.workspaceId(),
				entity.userId(),
				entity.email(),
				entity.memberRole(),
				entity.joinedAt());
	}
}
