package todoapp.pool;

import java.sql.Connection;
import java.sql.SQLException;

public interface ConnectionPool {
	Connection getConnection(int timeoutMs) throws SQLException, PoolExhaustedException, InterruptedException;

	boolean releaseConnection(PooledConnection connection) throws SQLException;
}
