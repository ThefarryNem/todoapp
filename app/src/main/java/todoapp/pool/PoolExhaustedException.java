package todoapp.pool;

import java.sql.SQLException;

public class PoolExhaustedException extends SQLException {
	public PoolExhaustedException(String message) {
		super(message);
	}
}
