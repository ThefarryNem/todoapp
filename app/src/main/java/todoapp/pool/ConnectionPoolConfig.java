package todoapp.pool;

public record ConnectionPoolConfig(PostgresJdbcUrl jdbcUrl,
		Secrets secrets,
		int initialPoolSize,
		int maxPoolSize,
		int connectionValidationTimeoutMillis,
		long connectionIdleThresholdMillis,
		long connectionMaxLifetimeMillis,
		long connectionAcquisitionTimeousMillis) {
	public ConnectionPoolConfig {
		if (jdbcUrl == null || jdbcUrl.toString().isBlank())
			ialthrow("jdbcUrl is either null, empty or whitespace");
		if (secrets == null)
			throw new NullPointerException("secrets is null");
		if (secrets.dbUserName() == null || secrets.dbUserName().isBlank())
			ialthrow("dbUserName is either null, empty or whitespace");
		if (secrets.dbPassword() == null || secrets.dbPassword().isBlank())
			ialthrow("dbPassword is either null, empty or whitespace");
		if (initialPoolSize < 0)
			ialthrow("Passed initialPoolSize < 0");
		if (maxPoolSize <= 0)
			ialthrow("Passed maxPoolSize <= 0");
		if (initialPoolSize > maxPoolSize)
			ialthrow("Initial pool size cannot be greater than max pool size");
		if (connectionValidationTimeoutMillis <= 0)
			ialthrow("Passed connection validation timeout <= 0");
		if (connectionIdleThresholdMillis > connectionMaxLifetimeMillis)
			ialthrow("Idle time cannot be greater than lifetime");
		if (connectionAcquisitionTimeousMillis <= 0)
			ialthrow("Passed connection aquisition time <= 0");
	}

	private static void ialthrow(String s) {
		throw new IllegalArgumentException(s);
	}

	public record Secrets(String dbUserName, String dbPassword) {
		@Override
		public String toString() {
			return "SecretsRecord";
		}
	}
}
