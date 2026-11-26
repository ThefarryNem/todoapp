package org.todoapp.pool;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

public class PooledConnection implements AutoCloseable {

	private final Connection connection;
	private final ConnectionPool pool;
	private final long createdAt;
	private volatile long lastReturnedAt;

	PooledConnection(ConnectionPool pool, String jdbcUrl, String dbUsername, String dbPassword)
			throws SQLException {
		this.pool = pool;
		connection = DriverManager.getConnection(jdbcUrl, dbUsername, dbPassword);
		lastReturnedAt = createdAt = System.currentTimeMillis();
	}

	@Override
	public void close() throws SQLException {
		pool.releaseConnection(this);
	}

	void destroy() throws SQLException {
		connection.close();
	}

	Connection raw() {
		return connection;
	}

	long createdAt() {
		return createdAt;
	}

	long lastReturnedAt() {
		return lastReturnedAt;
	}

	void markReturned() {
		this.lastReturnedAt = System.currentTimeMillis();
	}

	public PreparedStatement prepareStatement(String sql) throws SQLException {
		return connection.prepareStatement(sql);
	}

	public boolean isClosed() throws SQLException {
		return connection.isClosed();
	}
}
