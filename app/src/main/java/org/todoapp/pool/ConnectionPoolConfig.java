package org.todoapp.pool;

public record ConnectionPoolConfig(String jdbcUrl,
		String dbUserName,
		String dbPassword,
		int initialPoolSize,
		int maxPoolSize,
		int connectionValidationTimeoutSeconds,
		long connectionIdleThresholdMillis,
		long connectionMaxLifetimeMillis) {
	public ConnectionPoolConfig {
		if (initialPoolSize > maxPoolSize)
			ialthrow("Initial pool size cannot be greater than max pool size");
		if (connectionValidationTimeoutSeconds < 0)
			ialthrow("Passed time span is negative");
		if (connectionIdleThresholdMillis > connectionMaxLifetimeMillis)
			ialthrow("Idle time cannot be greater than lifetime");
	}

	void ialthrow(String s) {
		throw new IllegalArgumentException(s);
	}
}
