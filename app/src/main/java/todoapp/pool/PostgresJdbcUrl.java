package todoapp.pool;

public record PostgresJdbcUrl(String server, int port, String databaseName) {
	@Override
	public String toString() {
		return String.format("jdbc:postgresql://%s:%d/%s", server, port, databaseName);
	}
}
