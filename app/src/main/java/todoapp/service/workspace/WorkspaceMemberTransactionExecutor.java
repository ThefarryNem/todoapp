package todoapp.service.workspace;

import java.sql.Connection;
import java.sql.SQLException;

import todoapp.persistence.transaction.TransactionException;
import todoapp.persistence.transaction.TransactionManager;
import todoapp.service.authorization.CannotAssignOwnerRoleException;
import todoapp.service.authorization.WorkspaceAuthorizationException;
import todoapp.service.authorization.WorkspaceMembershipRequiredException;;

public final class WorkspaceMemberTransactionExecutor {
	@FunctionalInterface
	public interface WorkResult<T> {
		T execute(Connection connection)
				throws SQLException,
				WorkspaceAuthorizationException,
				CannotAssignOwnerRoleException,
				WorkspaceMembershipRequiredException;
	}

	@FunctionalInterface
	public interface Work {
		void execute(Connection connection)
				throws SQLException,
				WorkspaceAuthorizationException,
				CannotAssignOwnerRoleException,
				WorkspaceMembershipRequiredException;
	}

	@FunctionalInterface
	public interface AuthorizedWorkspaceWork<T> {
		T execute(Connection connection)
				throws SQLException,
				WorkspaceAuthorizationException,
				WorkspaceMembershipRequiredException;
	}

	public static <T> T inAuthorizedWorkspaceTransaction(
			TransactionManager transactionManager,
			AuthorizedWorkspaceWork<T> work)
			throws WorkspaceAuthorizationException,
			WorkspaceMembershipRequiredException, TransactionException {
		return transactionManager
				.<T, WorkspaceAuthorizationException, WorkspaceMembershipRequiredException>inTransaction2(
						work::execute);
	}

	public static <T> T inTransaction(TransactionManager transactionManager, WorkResult<T> work)
			throws WorkspaceAuthorizationException,
			CannotAssignOwnerRoleException,
			WorkspaceMembershipRequiredException, TransactionException {
		return transactionManager
				.<T, WorkspaceAuthorizationException, CannotAssignOwnerRoleException, WorkspaceMembershipRequiredException>inTransaction3(
						work::execute);
	}

	public static void runInTransaction(TransactionManager transactionManager, Work work)
			throws WorkspaceAuthorizationException,
			CannotAssignOwnerRoleException,
			WorkspaceMembershipRequiredException, TransactionException {
		transactionManager
				.<WorkspaceAuthorizationException, CannotAssignOwnerRoleException, WorkspaceMembershipRequiredException>runInTransaction3(
						work::execute);
	}

	private WorkspaceMemberTransactionExecutor() {
	}
}
