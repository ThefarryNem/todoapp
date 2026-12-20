package todoapp.persistence.pool;

import java.sql.SQLTransientConnectionException;

public class PoolExhaustedException extends SQLTransientConnectionException {
	public PoolExhaustedException(String message) {
		super(message);
	}
}
