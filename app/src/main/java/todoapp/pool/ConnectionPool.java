package todoapp.pool;

import java.sql.Connection;
import java.sql.SQLException;

public interface ConnectionPool {
	Connection getConnection() throws SQLException, PoolExhaustedException, InterruptedException;

	boolean releaseConnection(PooledConnection connection) throws SQLException;
}
