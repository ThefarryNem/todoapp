package todoapp.config;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;

import org.tomlj.Toml;
import org.tomlj.TomlInvalidTypeException;
import org.tomlj.TomlParseResult;

import io.github.cdimascio.dotenv.Dotenv;
import todoapp.pool.ConnectionPoolConfig;
import todoapp.pool.PostgresJdbcUrl;
import todoapp.security.password.Pbkdf2HasherConfig;

public class TomlConfigLoader implements ConfigLoader {
	private final String configFilePath;

	public TomlConfigLoader(String configFilePath) {
		this.configFilePath = configFilePath;
	}

	@Override
	public AppConfig getConfig() throws ConfigParseException {
		var filepath = Paths.get(configFilePath);
		TomlParseResult toml;
		try {
			toml = Toml.parse(filepath);
		} catch (IOException e) {
			// TODO: log
			e.printStackTrace();
			throw new ConfigParseException("Failed to load TOML configuration file", e);
		}

		if (toml.errors().size() > 0) {
			// TODO: log errors
			throw new ConfigParseException("Encountered errors while parsing TOML config file");
		}

		try {

			var envFilepath = toml.getString("env.filepath");
			var envFile = new File(envFilepath);
			var dotenv = Dotenv.configure()
					.directory(envFile.getParent())
					.filename(envFile.getName())
					.load();

			// creating connection pool config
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
