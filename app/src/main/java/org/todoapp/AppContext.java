package org.todoapp;

import org.todoapp.pool.ConnectionPool;

public record AppContext(ConnectionPool ConnectionPool) {
	@Override
	public String toString() {
		return "AppContext";
	}
}
