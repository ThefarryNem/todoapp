package todoapp.persistence.pool;

import java.util.Objects;

public record ConnectionPoolConfig(
		PostgresJdbcUrl jdbcUrl,
		Secrets secrets,
		PoolConfig pool,
		ConnectionConfig connection) {

	public ConnectionPoolConfig {
		Objects.requireNonNull(jdbcUrl, "jdbcUrl is null");
		Objects.requireNonNull(secrets, "secrets is null");
		Objects.requireNonNull(pool, "pool is null");
		Objects.requireNonNull(connection, "connection is null");
	}

	public record PostgresJdbcUrl(String server, int port, String databaseName) {
		public PostgresJdbcUrl {
			require(server != null && !server.isBlank(),
					"server is either null, empty or whitespace");
			require(databaseName != null && !databaseName.isBlank(),
					"databaseName is either null, empty or whitespace");
			require(port >= 1 && port <= 65_535,
					"port must be in [1, 65535] but was " + port);
		}

		@Override
		public String toString() {
			return String.format("jdbc:postgresql://%s:%d/%s", server, port, databaseName);
		}
	}

	public record Secrets(String dbUserName, String dbPassword) {
		public Secrets {
			require(dbUserName != null && !dbUserName.isBlank(),
					"dbUserName is either null, empty or whitespace");
			require(dbPassword != null && !dbPassword.isBlank(),
					"dbPassword is either null, empty or whitespace");
		}

		@Override
		public String toString() {
			return "Secrets[redacted]";
		}
	}

	public record PoolConfig(int minSize, int maxSize) {
		public PoolConfig {
			require(minSize >= 0,
					"minSize must be >= 0 but was " + minSize);
			require(maxSize > 0,
					"maxSize must be > 0 but was " + maxSize);
			require(minSize <= maxSize,
					"minSize (" + minSize + ") cannot be greater than maxSize (" + maxSize + ")");
		}
	}

	public record ConnectionConfig(
			int validationTimeoutSeconds,
			long idleThresholdMillis,
			long maxLifetimeMillis,
			long acquisitionTimeoutMillis) {

		public ConnectionConfig {
			require(validationTimeoutSeconds > 0,
					"validationTimeoutMillis must be > 0 but was " + validationTimeoutSeconds);
			require(acquisitionTimeoutMillis > 0,
					"acquisitionTimeoutMillis must be > 0 but was " + acquisitionTimeoutMillis);
			require(idleThresholdMillis >= 0,
					"idleThresholdMillis must be >= 0 but was " + idleThresholdMillis);
			require(maxLifetimeMillis > 0,
					"maxLifetimeMillis must be > 0 but was " + maxLifetimeMillis);
			require(idleThresholdMillis <= maxLifetimeMillis,
					"idleThresholdMillis (" + idleThresholdMillis
							+ ") cannot be greater than maxLifetimeMillis (" + maxLifetimeMillis + ")");
		}
	}

	private static void require(boolean condition, String s) {
		if (!condition)
			throw new IllegalArgumentException(s);
	}
}
