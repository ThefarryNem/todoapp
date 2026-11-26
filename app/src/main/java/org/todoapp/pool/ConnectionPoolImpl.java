package org.todoapp.pool;

import java.sql.SQLException;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import jakarta.annotation.Nullable;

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

	private final AtomicInteger totalConnectionCount = new AtomicInteger();
	private final AtomicBoolean closed = new AtomicBoolean();

	/**
	 * Guards the pool lifecycle. {@link #getConnection()} and
	 * {@link #releaseConnection(PooledConnection)} take the read lock;
	 * {@link #close()} takes the write lock. This makes close() wait for any
	 * in-flight acquire/release, and makes acquires block (or fail) once close
	 * has begun.
	 */
	private final ReentrantReadWriteLock lifecycleLock = new ReentrantReadWriteLock();

	public ConnectionPoolImpl(
			ConnectionPoolConfig cfg) throws SQLException {

		this.jdbcUrl = cfg.jdbcUrl();
		this.dbUsername = cfg.jdbcUrl();
		this.dbPassword = cfg.dbPassword();
		this.maxPoolSize = cfg.maxPoolSize();
		this.connectionValidationTimeoutSeconds = cfg.connectionValidationTimeoutSeconds();
		this.connectionIdleThresholdMillis = cfg.connectionIdleThresholdMillis();
		this.connectionMaxLifetimeMillis = cfg.connectionMaxLifetimeMillis();

		try {
			for (int i = 0; i < cfg.initialPoolSize(); i++) {
				unusedConnections.add(createConnection());
				totalConnectionCount.incrementAndGet();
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
			totalConnectionCount.set(0);
			throw e;
		}
	}

	@Override
	public @Nullable PooledConnection getConnection() throws SQLException {
		lifecycleLock.readLock().lock();
		try {
			if (closed.get()) {
				throw new IllegalStateException("Pool is closed, but attempted to get connection.");
			}

			// Try to reuse an idle connection. Discard stale ones and keep going.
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
				totalConnectionCount.decrementAndGet();
				try {
					connection.destroy();
				} catch (SQLException e) {
					// TODO: log
				}
			}

			// at this point there are no connections in the unused pool.
			// try to create new connection
			int reservedCount = totalConnectionCount.incrementAndGet();
			if (reservedCount > maxPoolSize) {
				totalConnectionCount.decrementAndGet();
				return null;
			}

			PooledConnection created;
			try {
				created = createConnection();
			} catch (SQLException e) {
				totalConnectionCount.decrementAndGet();
				throw e;
			}

			usedConnections.add(created);
			return created;
		} finally {
			lifecycleLock.readLock().unlock();
		}
	}

	@Override
	public boolean releaseConnection(PooledConnection connection) {
		if (connection == null) {
			// TODO: log
			return false;
		}

		lifecycleLock.readLock().lock();
		try {
			if (!usedConnections.remove(connection)) {
				return false;
			}

			if (closed.get()) {
				// pool is closed, so we destroy this connection.
				// TODO: log this occursence
				totalConnectionCount.decrementAndGet();
				try {
					connection.destroy();
				} catch (SQLException e) {
					// TODO: log
				}
				return true;
			}

			if (!isReusable(connection)) {
				// connection is too old or is too idle, so we destroy it
				totalConnectionCount.decrementAndGet();
				try {
					connection.destroy();
				} catch (SQLException e) {
					// TODO: log
				}
				return true;
			}

			// reset connection state before returning it.
			try {
				var raw = connection.raw();
				if (!raw.getAutoCommit()) {
					raw.rollback();
				}
				raw.setAutoCommit(true);
			} catch (SQLException e) {
				// TODO: log
				totalConnectionCount.decrementAndGet();
				try {
					connection.destroy();
				} catch (SQLException suppressed) {
					e.addSuppressed(suppressed);
				}
				return true;
			}

			connection.markReturned();
			unusedConnections.add(connection);
			return true;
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
			if (!closed.compareAndSet(false, true)) {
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
				totalConnectionCount.decrementAndGet();
				try {
					connection.destroy();
				} catch (SQLException e) {
					if (first == null)
						first = e;
					else
						first.addSuppressed(e);
				}
			}

			if (!usedConnections.isEmpty()) {
				// TODO: log
			}

			if (first != null) {
				throw first;
			}
		} finally {
			lifecycleLock.writeLock().unlock();
		}
	}

	public int getTotalConnectionCount() {
		return totalConnectionCount.get();
	}

	private boolean isReusable(PooledConnection c) {
		long now = System.currentTimeMillis();

		if (now - c.createdAt() > connectionMaxLifetimeMillis) {
			return false;
		}

		if (now - c.lastReturnedAt() <= connectionIdleThresholdMillis) {
			return true;
		}

		try {
			return c.raw().isValid(connectionValidationTimeoutSeconds);
		} catch (SQLException e) {
			// TODO: log
			return false;
		}
	}

	private PooledConnection createConnection() throws SQLException {
		return new PooledConnection(this, jdbcUrl, dbUsername, dbPassword);
	}
}
