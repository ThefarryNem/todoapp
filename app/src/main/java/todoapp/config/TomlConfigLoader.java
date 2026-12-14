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
import todoapp.App;
import todoapp.pool.ConnectionPoolConfig;
import todoapp.pool.PostgresJdbcUrl;
import todoapp.security.password.Pbkdf2HasherConfig;

public class TomlConfigLoader implements ConfigLoader {
	@Override
	public AppConfig getConfig() throws ConfigParseException {
		String tomlString;
		try (InputStream in = App.class.getResourceAsStream("/config.toml")) {
			if (in == null) {
				throw new IllegalStateException("config.toml not found on classpath");
			}
			tomlString = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new ConfigParseException("Failed to get configuration TOML file", e);
		}

		TomlParseResult toml = Toml.parse(tomlString);
		if (toml.errors().size() > 0) {
			throw new ConfigParseException("Encountered errors while parsing TOML config file: " + toml.errors());
		}

		Path envFile = Optional.ofNullable(System.getProperty("project.root"))
				.map(Path::of)
				.orElse(Path.of("."))
				.toAbsolutePath()
				.resolve(".env");

		Dotenv dotenv = Dotenv.configure()
				.directory(envFile.getParent().toString())
				.filename(envFile.getFileName().toString())
				.load();

		try {
			var server = toml.getString("database.server");
			var port = toml.getLong("database.port").intValue();
			var databaseName = toml.getString("database.name");

			var jdbcUrl = new PostgresJdbcUrl(server, port, databaseName);
			var dbUsername = dotenv.get("db_username");
			var dbPassword = dotenv.get("db_password");

			var initialPoolSize = toml.getLong("database.pool.initial_size")
					.intValue();
			var maxPoolSize = toml.getLong("database.pool.max_size").intValue();

			var connectionValidationTimeoutMillis = toml.getLong("database.pool.connection.validation_timeout_millis")
					.intValue();
			var connectionIdleThresholdMillis = toml.getLong("database.pool.connection.idle_threshold_millis");
			var connectionMaxLifetimeMillis = toml.getLong("database.pool.connection.max_lifetime_millis");
			int connectionAcquisitionTimeoutMillis = toml.getLong("database.pool.connection.acquisition_timeout_millis")
					.intValue();

			int iterations = toml.getLong("auth.password.pbkdf2.iterations").intValue();
			int saltBytes = toml.getLong("auth.password.pbkdf2.salt_bytes").intValue();
			int keyBytes = toml.getLong("auth.password.pbkdf2.key_bytes").intValue();

			return new AppConfig(
					new ConnectionPoolConfig(
							jdbcUrl,
							new ConnectionPoolConfig.Secrets(dbUsername, dbPassword),
							initialPoolSize,
							maxPoolSize,
							connectionValidationTimeoutMillis,
							connectionIdleThresholdMillis,
							connectionMaxLifetimeMillis,
							connectionAcquisitionTimeoutMillis),
					new Pbkdf2HasherConfig(iterations, saltBytes, keyBytes));
		} catch (IllegalArgumentException | TomlInvalidTypeException e) {
			throw new ConfigParseException("Failed to parse config", e);
		}
	}
}
