package todoapp.pool;

import java.sql.SQLException;

public interface ConnectionPool {
	PooledConnection getConnection(int timeoutMs) throws SQLException, PoolExhaustedException, InterruptedException;

	boolean releaseConnection(PooledConnection connection) throws SQLException;
}
