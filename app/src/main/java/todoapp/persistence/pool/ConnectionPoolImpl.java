package todoapp.persistence.pool;

import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.SQLTransientConnectionException;
import java.util.Objects;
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

	private volatile long acquisitionTimeoutMillis;

	public ConnectionPoolImpl(ConnectionPoolConfig cfg) throws SQLException {
		this.cfg = Objects.requireNonNull(cfg);
		this.permits = new Semaphore(cfg.pool().maxSize());
		this.acquisitionTimeoutMillis = cfg.connection().acquisitionTimeoutMillis();

		try {
			for (int i = 0; i < cfg.pool().minSize(); i++) {
				unusedConnections.add(createConnection());
			}
		} catch (SQLException e) {
			PooledConnection connection;
			while ((connection = unusedConnections.poll()) != null) {
				try {
					connection.destroy();
				} catch (SQLException cleanupException) {
					e.addSuppressed(cleanupException);
				}
			}
			throw e;
		}
	}

	@Override
	public PooledConnection getConnection() throws SQLException {
		lifecycleLock.readLock().lock();
		try {
			if (closed.get()) {
				throw new SQLException("Connection pool is closed.");
			}

			if (!acquirePermit()) {
				throw new PoolExhaustedException(
						"Timed out after " + acquisitionTimeoutMillis
								+ " ms waiting for a connection.");
			}

			boolean handedOut = false;
			try {
				PooledConnection connection = borrowOrCreate();
				handedOut = true;
				return connection;
			} finally {
				if (!handedOut) {
					permits.release();
				}
			}
		} finally {
			lifecycleLock.readLock().unlock();
		}
	}

	private boolean acquirePermit() throws SQLException {
		try {
			if (acquisitionTimeoutMillis == 0) {
				permits.acquire();
				return true;
			}

			return permits.tryAcquire(acquisitionTimeoutMillis, TimeUnit.MILLISECONDS);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new SQLException(
					"Interrupted while waiting for a connection.", e);
		}
	}

	@Override
	public Connection getConnection(String username, String password)
			throws SQLException {
		boolean configuredCredentialsMatch = Objects.equals(username, cfg.secrets().dbUserName())
				&& Objects.equals(password, cfg.secrets().dbPassword());

		if (!configuredCredentialsMatch) {
			throw new SQLFeatureNotSupportedException(
					"This pool does not support per-call credentials.");
		}

		return getConnection();
	}

	private PooledConnection borrowOrCreate() throws SQLException {
		PooledConnection connection;

		while ((connection = unusedConnections.poll()) != null) {
			if (isReusable(connection)) {
				usedConnections.add(connection);
				return connection;
			}

			try {
				connection.destroy();
			} catch (SQLException e) {
				LOGGER.log(Level.WARNING, "Failed to destroy a stale connection.", e);
			}
		}

		PooledConnection created = createConnection();
		usedConnections.add(created);
		return created;
	}

	@Override
	public void releaseConnection(PooledConnection connection)
			throws SQLException {
		if (connection == null) {
			return;
		}

		lifecycleLock.readLock().lock();
		try {
			if (!usedConnections.remove(connection)) {
				return;
			}

			try {
				if (closed.get()) {
					try {
						connection.destroy();
					} catch (SQLException e) {
						LOGGER.log(Level.WARNING, "Failed to destroy a returned connection.", e);
					}
					return;
				}

				try {
					if (!connection.getAutoCommit()) {
						connection.rollback();
					}
					connection.setAutoCommit(true);
					connection.markReturned();
					unusedConnections.add(connection);
				} catch (SQLException resetException) {
					try {
						connection.destroy();
					} catch (SQLException destroyException) {
						resetException.addSuppressed(destroyException);
					}
					throw resetException;
				}
			} finally {
				permits.release();
			}
		} finally {
			lifecycleLock.readLock().unlock();
		}
	}

	@Override
	public void close() throws SQLException {
		lifecycleLock.writeLock().lock();
		try {
			if (!closed.compareAndSet(false, true)) {
				return;
			}

			SQLException firstException = null;
			PooledConnection connection;

			while ((connection = unusedConnections.poll()) != null) {
				try {
					connection.destroy();
				} catch (SQLException e) {
					if (firstException == null) {
						firstException = e;
					} else {
						firstException.addSuppressed(e);
					}
				}
			}

			if (!usedConnections.isEmpty()) {
				LOGGER.log(Level.WARNING, "Closing pool with {0,number,#} connection(s) still checked out.",
						new Object[] { usedConnections.size() });
			}

			if (firstException != null) {
				throw firstException;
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
			return connection.isValid(
					cfg.connection().validationTimeoutSeconds());
		} catch (SQLException e) {
			LOGGER.log(Level.FINE, "Connection validation failed; discarding connection.", e);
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

	@Override
	public PrintWriter getLogWriter() {
		return null;
	}

	@Override
	public void setLogWriter(PrintWriter out) throws SQLException {
		if (out != null) {
			throw new SQLFeatureNotSupportedException(
					"Configure logging through java.util.logging instead.");
		}
	}

	@Override
	public int getLoginTimeout() {
		long millis = acquisitionTimeoutMillis;
		if (millis == 0) {
			return 0;
		}

		long seconds = Math.ceilDiv(millis, 1000);
		return (int) Math.min(seconds, Integer.MAX_VALUE);
	}

	@Override
	public void setLoginTimeout(int seconds) throws SQLException {
		if (seconds < 0) {
			throw new SQLException("Login timeout cannot be negative.");
		}
		acquisitionTimeoutMillis = TimeUnit.SECONDS.toMillis(seconds);
	}

	@Override
	public Logger getParentLogger() {
		return LOGGER;
	}

	@Override
	public <T> T unwrap(Class<T> iface) throws SQLException {
		if (iface == null) {
			throw new SQLException("Interface must not be null.");
		}
		if (iface.isInstance(this)) {
			return iface.cast(this);
		}
		throw new SQLException("Not a wrapper for " + iface.getName());
	}

	@Override
	public boolean isWrapperFor(Class<?> iface) {
		return iface != null && iface.isInstance(this);
	}
}
