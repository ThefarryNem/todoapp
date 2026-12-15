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
import todoapp.pool.ConnectionPoolConfig;
import todoapp.pool.ConnectionPoolConfig.*;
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
			int initialPoolSize = toIntExact(toml, "database.pool.initial_size");
			int maxPoolSize = toIntExact(toml, "database.pool.max_size");
			long validationTimeout = toml.getLong("database.pool.connection.validation_timeout_millis");
			long idleThreshold = toml.getLong("database.pool.connection.idle_threshold_millis");
			long maxLifetime = toml.getLong("database.pool.connection.max_lifetime_millis");
			int acquisitionTimeout = toIntExact(toml, "database.pool.connection.acquisition_timeout_millis");

			int pbkdf2Iterations = toIntExact(toml, "auth.password.pbkdf2.iterations");
			int pbkdf2SaltBytes = toIntExact(toml, "auth.password.pbkdf2.salt_bytes");
			int pbkdf2KeyBytes = toIntExact(toml, "auth.password.pbkdf2.key_bytes");

			int tomcatPort = toIntExact(toml, "tomcat.port");

			PostgresJdbcUrl jdbcUrl = new PostgresJdbcUrl(
					toml.getString("database.server"),
					dbPort,
					toml.getString("database.name"));

			Secrets secrets = new Secrets(
					dotenv.get("db_username"),
					dotenv.get("db_password"));

			PoolConfig pool = new PoolConfig(initialPoolSize, maxPoolSize);

			ConnectionConfig connection = new ConnectionConfig(
					validationTimeout,
					idleThreshold,
					maxLifetime,
					acquisitionTimeout);

			return new AppConfig(
					new ConnectionPoolConfig(jdbcUrl, secrets, pool, connection),
					new Pbkdf2HasherConfig(pbkdf2Iterations, pbkdf2SaltBytes, pbkdf2KeyBytes),
					new TomcatConfig(tomcatPort));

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
