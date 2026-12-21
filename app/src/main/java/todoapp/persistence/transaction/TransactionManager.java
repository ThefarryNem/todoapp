package todoapp.persistence.transaction;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import todoapp.persistence.pool.ConnectionPool;

public final class TransactionManager {
	private final DataSource dataSource;
	private final ThreadLocal<Boolean> active = ThreadLocal.withInitial(() -> false);

	public TransactionManager(DataSource dataSource) {
		this.dataSource = dataSource;
	}

	// i dislike that java:
	// a) has checked exceptions
	// b) doesn't have an exception union type to allow for function interfaces like
	// this to throw more than 1 exception type;
	// instead, it upcasts all exceptions to the base type Exception,
	// which makes the method declare that it throws the base Exception,
	// which is rather awful for those who want to actually use the checked
	// exception type system.
	//
	// godawful language

	@FunctionalInterface
	public interface TransactionCallback<T, E extends Exception> {
		T execute(Connection conn) throws E, SQLException;
	}

	@FunctionalInterface
	public interface TransactionCallback2<T, E1 extends Exception, E2 extends Exception> {
		T execute(Connection conn) throws E1, E2, SQLException;
	}

	@FunctionalInterface
	public interface TransactionCallback3<T, E1 extends Exception, E2 extends Exception, E3 extends Exception> {
		T execute(Connection conn) throws E1, E2, E3, SQLException;
	}

	@FunctionalInterface
	public interface TransactionCallback4<T, E1 extends Exception, E2 extends Exception, E3 extends Exception, E4 extends Exception> {
		T execute(Connection conn) throws E1, E2, E3, E4, SQLException;
	}

	public <T, E extends Exception> T inTransaction(
			TransactionCallback<T, E> callback) throws E, TransactionException {
		return this.<T, E, RuntimeException>inTransaction2(callback::execute);
	}

	public <T, E1 extends Exception, E2 extends Exception> T inTransaction2(
			TransactionCallback2<T, E1, E2> callback) throws E1, E2, TransactionException {

		return this.<T, E1, E2, RuntimeException>inTransaction3(callback::execute);
	}

	public <T, E1 extends Exception, E2 extends Exception, E3 extends Exception> T inTransaction3(
			TransactionCallback3<T, E1, E2, E3> callback) throws E1, E2, E3, TransactionException {
		return this.<T, E1, E2, E3, RuntimeException>inTransaction4(callback::execute);
	}

	public <T, E1 extends Exception, E2 extends Exception, E3 extends Exception, E4 extends Exception> T inTransaction4(
			TransactionCallback4<T, E1, E2, E3, E4> callback) throws E1, E2, E3, E4, TransactionException {
		if (active.get()) {
			throw new IllegalStateException(
					"Nested transactions are not supported. Pass the Connection to inner calls instead.");
		}

		Connection conn;
		try {
			conn = dataSource.getConnection();
		} catch (SQLException e) {
			throw new TransactionException("Failed to acquire connection from pool", e);
		}

		active.set(true);
		try {
			try {
				conn.setAutoCommit(false);
			} catch (SQLException e) {
				throw new TransactionException("Failed to begin transaction", e);
			}

			T result;
			try {
				result = callback.execute(conn);
			} catch (Throwable t) {
				try {
					conn.rollback();
				} catch (SQLException rollbackEx) {
					t.addSuppressed(rollbackEx);
				}

				if (t instanceof SQLException sqlEx) {
					throw new TransactionException("Transaction operation failed", sqlEx);
				}
				if (t instanceof RuntimeException re) {
					throw re;
				}
				if (t instanceof Error err) {
					throw err;
				}

				TransactionManager.rethrowChecked(t);
				throw new AssertionError("unreachable");
			}
			try {
				conn.commit();
			} catch (SQLException commitEx) {
				try {
					conn.rollback();
				} catch (SQLException rollbackEx) {
					commitEx.addSuppressed(rollbackEx);
				}
				throw new TransactionException("Failed to commit transaction", commitEx);
			}

			return result;
		} finally {
			active.remove();
			try {
				conn.setAutoCommit(true);
			} catch (SQLException ignored) {
				// Pool health checks will evict a broken connection.
			}
			try {
				conn.close();
			} catch (SQLException ignored) {
				// See above.
			}
		}

	}

	@SuppressWarnings("unchecked")
	private static <E1 extends Exception, E2 extends Exception, E3 extends Exception, E4 extends Exception> void rethrowChecked(
			Throwable t) throws E1, E2, E3 {
		throw (E1) t;
	}

	@FunctionalInterface
	public interface TransactionRunnable<E extends Exception> {
		void execute(Connection connection) throws E, SQLException;
	}

	@FunctionalInterface
	public interface TransactionRunnable2<E1 extends Exception, E2 extends Exception> {
		void execute(Connection connection) throws E1, E2, SQLException;
	}

	@FunctionalInterface
	public interface TransactionRunnable3<E1 extends Exception, E2 extends Exception, E3 extends Exception> {
		void execute(Connection connection) throws E1, E2, E3, SQLException;
	}

	@FunctionalInterface
	public interface TransactionRunnable4<E1 extends Exception, E2 extends Exception, E3 extends Exception, E4 extends Exception> {
		void execute(Connection connection) throws E1, E2, E3, E4, SQLException;
	}

	public <E extends Exception> void runInTransaction(
			TransactionRunnable<E> runnable) throws E, TransactionException {
		this.<E, RuntimeException>runInTransaction2(runnable::execute);
	}

	public <E1 extends Exception, E2 extends Exception> void runInTransaction2(
			TransactionRunnable2<E1, E2> runnable) throws E1, E2, TransactionException {
		this.<E1, E2, RuntimeException>runInTransaction3(runnable::execute);
	}

	public <E1 extends Exception, E2 extends Exception, E3 extends Exception> void runInTransaction3(
			TransactionRunnable3<E1, E2, E3> runnable)
			throws E1, E2, E3, TransactionException {
		this.<Void, E1, E2, E3>inTransaction3(conn -> {
			runnable.execute(conn);
			return null;
		});
	}

	public <E1 extends Exception, E2 extends Exception, E3 extends Exception, E4 extends Exception> void runInTransaction4(
			TransactionRunnable4<E1, E2, E3, E4> runnable)
			throws E1, E2, E3, E4, TransactionException {
		this.<Void, E1, E2, E3, E4>inTransaction4(conn -> {
			runnable.execute(conn);
			return null;
		});
	}
}
