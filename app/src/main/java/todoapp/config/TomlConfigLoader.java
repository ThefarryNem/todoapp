package todoapp.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Optional;

import org.tomlj.Toml;
import org.tomlj.TomlInvalidTypeException;
import org.tomlj.TomlParseResult;

import io.github.cdimascio.dotenv.Dotenv;
import io.github.cdimascio.dotenv.DotenvException;
import todoapp.TomcatConfig;
import todoapp.persistence.initializer.SchemaInitializerConfig;
import todoapp.persistence.pool.ConnectionPoolConfig;
import todoapp.persistence.pool.ConnectionPoolConfig.ConnectionConfig;
import todoapp.persistence.pool.ConnectionPoolConfig.PoolConfig;
import todoapp.persistence.pool.ConnectionPoolConfig.PostgresJdbcUrl;
import todoapp.persistence.pool.ConnectionPoolConfig.Secrets;
import todoapp.security.password.Pbkdf2HasherConfig;

public class TomlConfigLoader implements ConfigLoader {

	@Override
	public String source() {
		return TomlConfigLoader.class.getResource("/config.toml").toString();
	}

	@Override
	public AppConfig getConfig() throws ConfigParseException {
		TomlParseResult toml = Toml.parse(getTomlString());
		if (toml.errors().size() > 0) {
			throw new ConfigParseException("Encountered errors while parsing TOML config file: " + toml.errors());
		}

		var dotenv = getDotenv();

		try {
			int dbPort = toIntExact(toml, "database.port");
			int initialPoolSize = toIntExact(toml, "database.pool.min_size");
			int maxPoolSize = toIntExact(toml, "database.pool.max_size");

			int validationTimeout = toIntExact(toml, "database.pool.connection.validation_timeout_seconds");
			long idleThreshold = toml.getLong("database.pool.connection.idle_threshold_millis");
			long maxLifetime = toml.getLong("database.pool.connection.max_lifetime_millis");
			long acquisitionTimeout = toml.getLong("database.pool.connection.acquisition_timeout_millis");

			boolean initializeSchema = toml.getBoolean("database.schema.initialize");
			boolean wipeSchema = toml.getBoolean("database.schema.wipe");
			boolean populateSchema = toml.getBoolean("database.schema.populate");

			int pbkdf2Iterations = toIntExact(toml, "auth.password.pbkdf2.iterations");
			int pbkdf2SaltBytes = toIntExact(toml, "auth.password.pbkdf2.salt_bytes");
			int pbkdf2KeyBytes = toIntExact(toml, "auth.password.pbkdf2.key_bytes");

			int tomcatPort = toIntExact(toml, "tomcat.port");

			var jdbcUrl = new PostgresJdbcUrl(
					toml.getString("database.server"),
					dbPort,
					toml.getString("database.name"));

			var secrets = new Secrets(
					dotenv.get("db_username"),
					dotenv.get("db_password"));

			var poolConfig = new PoolConfig(initialPoolSize, maxPoolSize);

			var connectionConfig = new ConnectionConfig(
					validationTimeout,
					idleThreshold,
					maxLifetime,
					acquisitionTimeout);

			return new AppConfig(
					new ConnectionPoolConfig(
							jdbcUrl,
							secrets,
							poolConfig,
							connectionConfig),
					new SchemaInitializerConfig(
							initializeSchema,
							wipeSchema,
							populateSchema),
					new Pbkdf2HasherConfig(
							pbkdf2Iterations,
							pbkdf2SaltBytes,
							pbkdf2KeyBytes),
					new TomcatConfig(
							tomcatPort));

		} catch (IllegalArgumentException | TomlInvalidTypeException e) {
			throw new ConfigParseException("Failed to parse config", e);
		}
	}

	private String getTomlString() {
		try (InputStream in = TomlConfigLoader.class.getResourceAsStream("/config.toml")) {
			if (in == null) {
				throw new IllegalStateException("config.toml not found on classpath");
			}
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new ConfigParseException("Failed to get configuration TOML file", e);
		}
	}

	private Dotenv getDotenv() {
		Path envFile = Optional.ofNullable(System.getProperty("project.root"))
				.map(Path::of)
				.orElse(Path.of("."))
				.toAbsolutePath()
				.resolve(".env");

		try {
			return Dotenv.configure()
					.directory(envFile.getParent().toString())
					.filename(envFile.getFileName().toString())
					.load();
		} catch (DotenvException e) {
			throw new ConfigParseException("Failed to load .env file", e);
		}
	}

	private static int toIntExact(TomlParseResult toml, String dottedStr) {
		return Math.toIntExact(toml.getLong(dottedStr));
	}
}
