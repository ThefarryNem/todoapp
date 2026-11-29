package todoapp.pool;

import java.sql.SQLException;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ConnectionPoolImpl implements ConnectionPool, AutoCloseable {

	private final String jdbcUrl;
	private final String dbUsername;
	private final String dbPassword;

	private final int maxPoolSize;
	private final int connectionValidationTimeoutSeconds;
	private final long connectionIdleThresholdMillis;
	private final long connectionMaxLifetimeMillis;

	private final ConcurrentLinkedQueue<PooledConnection> unusedConnections = new ConcurrentLinkedQueue<>();
	private final ConcurrentLinkedQueue<PooledConnection> usedConnections = new ConcurrentLinkedQueue<>();

	private final AtomicBoolean closed = new AtomicBoolean();

	private final ReentrantReadWriteLock lifecycleLock = new ReentrantReadWriteLock();
	private final Semaphore permits;

	public ConnectionPoolImpl(ConnectionPoolConfig cfg)
			throws SQLException {
		jdbcUrl = cfg.jdbcUrl();
		dbUsername = cfg.jdbcUrl();
		dbPassword = cfg.dbPassword();
		maxPoolSize = cfg.maxPoolSize();
		connectionValidationTimeoutSeconds = cfg.connectionValidationTimeoutSeconds();
		connectionIdleThresholdMillis = cfg.connectionIdleThresholdMillis();
		connectionMaxLifetimeMillis = cfg.connectionMaxLifetimeMillis();
		permits = new Semaphore(maxPoolSize);

		try {
			for (int i = 0; i < cfg.initialPoolSize(); i++) {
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
	public PooledConnection getConnection(int timeoutMs)
			throws SQLException, PoolExhaustedException, InterruptedException {
		lifecycleLock.readLock().lock();
		try {
			if (closed.get()) {
				throw new IllegalStateException("Pool is closed, but attempted to get connection.");
			}

			if (!permits.tryAcquire(timeoutMs, TimeUnit.MILLISECONDS)) {
				throw new PoolExhaustedException(
						"Attempted to get a connection, but timed out after " + timeoutMs + "ms");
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
				// TODO: log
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
						// TODO: log
					}
					return true;
				}
				var raw = connection.raw();
				if (!raw.getAutoCommit()) {
					raw.rollback();
				}
				raw.setAutoCommit(true);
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
				// we called close while there are some used connections
				// TODO: log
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

		if (now - connection.createdAt() > connectionMaxLifetimeMillis) {
			return false;
		}

		if (now - connection.lastReturnedAt() <= connectionIdleThresholdMillis) {
			return true;
		}

		try {
			return connection.raw().isValid(connectionValidationTimeoutSeconds);
		} catch (SQLException e) {
			// TODO: log
			return false;
		}
	}

	private PooledConnection createConnection() throws SQLException {
		return new PooledConnection(this, jdbcUrl, dbUsername, dbPassword);
	}
}
