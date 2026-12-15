package todoapp.pool;

import java.sql.SQLException;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ConnectionPoolImpl implements ConnectionPool {
	private static final Logger LOGGER = Logger.getLogger(ConnectionPoolImpl.class.getName());

	private final ConnectionPoolConfig cfg;

	private final ConcurrentLinkedQueue<PooledConnection> unusedConnections = new ConcurrentLinkedQueue<>();
	private final ConcurrentLinkedQueue<PooledConnection> usedConnections = new ConcurrentLinkedQueue<>();

	private final AtomicBoolean closed = new AtomicBoolean();

	private final ReentrantReadWriteLock lifecycleLock = new ReentrantReadWriteLock();
	private final Semaphore permits;

	public ConnectionPoolImpl(ConnectionPoolConfig cfg)
			throws SQLException {
		this.cfg = cfg;
		permits = new Semaphore(cfg.pool().maxSize());

		try {
			for (int i = 0; i < cfg.pool().initialSize(); i++) {
				unusedConnections.add(createConnection());
			}
		} catch (SQLException e) {
			// rollback partial initialization so we don't leak connections.
			PooledConnection c;
			while ((c = unusedConnections.poll()) != null) {
				try {
					c.destroy();
				} catch (SQLException suppressed) {
					e.addSuppressed(suppressed);
				}
			}
			throw e;
		}
	}

	@Override
	public PooledConnection getConnection()
			throws SQLException, PoolExhaustedException, InterruptedException {
		lifecycleLock.readLock().lock();
		try {
			if (closed.get()) {
				throw new IllegalStateException("Pool is closed, but attempted to get connection.");
			}

			if (!permits.tryAcquire(cfg.connection().acquisitionTimeoutMillis(), TimeUnit.MILLISECONDS)) {
				throw new PoolExhaustedException(
						"Attempted to get a connection, but timed out after "
								+ cfg.connection().acquisitionTimeoutMillis()
								+ "ms");
			}

			boolean handedOut = false;

			try {
				PooledConnection connection = borrowOrCreate();
				handedOut = true;
				return connection;
			} finally {
				if (!handedOut)
					permits.release();
			}
		} finally {
			lifecycleLock.writeLock().unlock();
		}
	}

	private PooledConnection borrowOrCreate() throws SQLException {
		while (true) {
			PooledConnection connection = unusedConnections.poll();
			if (connection == null) {
				break;
			}
			if (isReusable(connection)) {
				usedConnections.add(connection);
				return connection;
			}

			// at this point the connection is stale, we delete it.
			try {
				connection.destroy();
			} catch (SQLException e) {
				LOGGER.log(Level.WARNING, "Failed to destroy connection during borrow/create cleanup", e);
			}
		}

		PooledConnection created = createConnection();
		usedConnections.add(created);
		return created;
	}

	@Override
	public boolean releaseConnection(PooledConnection connection) throws SQLException {
		if (connection == null)
			return false;

		lifecycleLock.readLock().lock();
		try {
			if (!usedConnections.remove(connection))
				return false;

			try {
				if (closed.get() || !isReusable(connection)) {
					try {
						connection.destroy();
					} catch (SQLException e) {
						LOGGER.log(Level.WARNING, "Failed to destroy non-reusable connection", e);
					}
					return true;
				}
				if (!connection.getAutoCommit()) {
					connection.rollback();
				}
				connection.setAutoCommit(true);
				connection.markReturned();

				unusedConnections.add(connection);
				return true;
			} finally {
				permits.release();
			}
		} finally {
			lifecycleLock.readLock().unlock();
		}
	}

	// closes only unused connections.
	// used connections are closed only when returned to the pool.
	@Override
	public void close() throws SQLException {
		lifecycleLock.writeLock().lock();
		try {
			var isOpen = closed.compareAndSet(false, true);
			if (!isOpen) {
				// pool is already closed.
				return;
			}

			// holy shit this sucks.
			// i hate this.
			// this is why rust is better
			// for having errors as return types
			SQLException first = null;
			PooledConnection connection;
			while ((connection = unusedConnections.poll()) != null) {
				try {
					connection.destroy();
				} catch (SQLException e) {
					if (first == null)
						first = e;
					else
						first.addSuppressed(e);
				} finally {
					permits.release();

				}
			}

			if (!usedConnections.isEmpty()) {
				LOGGER.log(Level.WARNING, "Closing connection pool with {0} connections still checked out",
						usedConnections.size());
			}

			if (first != null) {
				throw first;
			}
		} finally {
			lifecycleLock.writeLock().unlock();
		}
	}

	private boolean isReusable(PooledConnection connection) {
		long now = System.currentTimeMillis();

		if (now - connection.createdAt() > cfg.connection().maxLifetimeMillis()) {
			return false;
		}

		if (now - connection.lastReturnedAt() <= cfg.connection().idleThresholdMillis()) {
			return true;
		}

		try {
			int millis = (int) Math.ceil((double) cfg.connection().validationTimeoutMillis() / 1000);
			return connection.isValid(millis);
		} catch (SQLException e) {
			LOGGER.log(Level.FINE, "Connection validation failed; connection will be discarded", e);
			return false;
		}
	}

	private PooledConnection createConnection() throws SQLException {
		return new PooledConnection(
				this,
				cfg.jdbcUrl().toString(),
				cfg.secrets().dbUserName(),
				cfg.secrets().dbPassword());
	}
}
