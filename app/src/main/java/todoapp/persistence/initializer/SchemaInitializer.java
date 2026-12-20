package todoapp.persistence.initializer;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.sql.DataSource;

public final class SchemaInitializer {

	private static final Logger LOG = Logger.getLogger(SchemaInitializer.class.getName());

	private static final String DROP_RESOURCE = "/sql/drop-schema.sql";
	private static final String SCHEMA_RESOURCE = "/sql/init-schema.sql";

	private final DataSource dataSource;
	private final SchemaInitializerConfig config;

	public SchemaInitializer(DataSource dataSource, SchemaInitializerConfig config) {
		this.dataSource = dataSource;
		this.config = config;
	}

	public void initialize() {
		if (!config.initialize() && !config.eraseSchema() && !config.populate()) {
			LOG.info("Schema initialization disabled and no erase/populate requested — skipping");
			return;
		}

		try (Connection connection = dataSource.getConnection()) {
			boolean previousAutoCommit = connection.getAutoCommit();
			connection.setAutoCommit(false);
			try {
				if (config.eraseSchema()) {
					LOG.warning("Erasing database schema (eraseSchema=true)");
					executeScript(connection, DROP_RESOURCE);
				}
				if (config.initialize()) {
					executeScript(connection, SCHEMA_RESOURCE);
					LOG.info("Database schema initialised");
				}

				connection.commit();
			} catch (SQLException | IOException e) {
				rollbackQuietly(connection, e);
				throw new SchemaInitializationException("Schema initialisation failed", e);
			} finally {
				connection.setAutoCommit(previousAutoCommit);
			}
		} catch (SQLException e) {
			throw new SchemaInitializationException("Could not obtain database connection", e);
		}
	}

	private static void executeScript(Connection connection, String resource) throws IOException, SQLException {
		String ddl = readScript(resource);
		try (Statement statement = connection.createStatement()) {
			statement.execute(ddl);
		}
	}

	private static String readScript(String resource) throws IOException {
		try (InputStream in = SchemaInitializer.class.getResourceAsStream(resource)) {
			if (in == null) {
				throw new IOException("Script not found on classpath: " + resource);
			}
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	private static void rollbackQuietly(Connection connection, Exception cause) {
		try {
			connection.rollback();
		} catch (SQLException rollbackError) {
			cause.addSuppressed(rollbackError);
		}
	}
}
