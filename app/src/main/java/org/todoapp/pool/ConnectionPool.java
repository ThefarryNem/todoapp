package org.todoapp.pool;

import java.sql.SQLException;

public interface ConnectionPool {
	PooledConnection getConnection() throws SQLException;

	boolean releaseConnection(PooledConnection connection) throws SQLException;
}
