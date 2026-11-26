package todoapp;

import todoapp.pool.ConnectionPool;

public record AppContext(ConnectionPool ConnectionPool) {
	@Override
	public String toString() {
		return "AppContext";
	}
}
