package todoapp.persistence.pool;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

public interface ConnectionPool extends AutoCloseable, DataSource {
	void releaseConnection(PooledConnection connection) throws SQLException;
}
