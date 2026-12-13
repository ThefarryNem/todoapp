package todoapp.pool;

public record ConnectionPoolConfig(String jdbcUrl,
		String dbUserName,
		String dbPassword,
		int initialPoolSize,
		int maxPoolSize,
		int connectionValidationTimeoutSeconds,
		long connectionIdleThresholdMillis,
		long connectionMaxLifetimeMillis,
		long connectionAquisitionTimeousMillis) {
	public ConnectionPoolConfig {
		if (initialPoolSize > maxPoolSize)
			ialthrow("Initial pool size cannot be greater than max pool size");
		if (connectionValidationTimeoutSeconds < 0)
			ialthrow("Passed time span is negative");
		if (connectionIdleThresholdMillis > connectionMaxLifetimeMillis)
			ialthrow("Idle time cannot be greater than lifetime");
		if (connectionAquisitionTimeousMillis < 0)
			ialthrow("Connection aquisition time is <0");
	}

	void ialthrow(String s) {
		throw new IllegalArgumentException(s);
	}
}
