package todoapp;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.catalina.LifecycleException;

import jakarta.annotation.Nullable;
import todoapp.config.AppConfig;
import todoapp.config.ConfigLoader;
import todoapp.config.CredentialsLoader;
import todoapp.config.CredentialsLoaderDotenv;
import todoapp.config.TomlConfigLoader;
import todoapp.persistence.initializer.SchemaInitializationException;
import todoapp.persistence.pool.ConnectionPool;
import todoapp.persistence.pool.ConnectionPoolConfig.Secrets;

public final class App {

	private static final Logger LOGGER = Logger.getLogger(App.class.getName());

	public static void main(String[] args) {
		LogBootstrapper.configure();

		LOGGER.info("Application starting");

		Map<String, String> options = parseCliArgs(args);

		var credentialsLoader = new CredentialsLoaderDotenv(options.get("secrets"));
		var secrets = credentialsLoader
				.getSecrets();

		LOGGER.log(Level.INFO, "Database secrets loaded from {0}", credentialsLoader.source());

		var configLoader = new TomlConfigLoader();
		var appConfig = configLoader.getConfig(secrets);

		LOGGER.log(Level.INFO, "Configuration loaded from {0}", configLoader.source());

		AppContext appContext;
		try {
			appContext = AppContext.create(appConfig);
		} catch (SchemaInitializationException e) {
			LOGGER.log(Level.SEVERE, "Failed to initialize schema", e);
			return;
		}

		try {
			TomcatBootstrapper.initTomcat(appContext, appConfig.tomcatConfig());
		} catch (LifecycleException e) {
			try {
				if (appContext.persistence().dataSource() instanceof ConnectionPool pool) {
					pool.close();
				}
			} catch (Exception closeEx) {
				LOGGER.log(Level.WARNING, "Failed to close connection pool during shutdown", closeEx);
			}
			System.exit(1);
		}
	}

	private static Map<String, String> parseCliArgs(String[] args) {
		Map<String, String> options = new LinkedHashMap<>();

		for (int i = 0; i < args.length; i++) {
			String arg = args[i];

			if (!arg.startsWith("--") || arg.length() == 2) {
				throw new IllegalArgumentException("Expected a --flag, got: " + arg);
			}

			String flag;
			String value;

			int equalsIndex = arg.indexOf('=');
			if (equalsIndex >= 0) {
				flag = arg.substring(2, equalsIndex);
				value = arg.substring(equalsIndex + 1);
			} else {
				flag = arg.substring(2);

				if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
					throw new IllegalArgumentException("--" + flag + " requires a value");
				}

				value = args[++i];
			}

			if (options.putIfAbsent(flag, value) != null) {
				throw new IllegalArgumentException("Flag provided more than once: --" + flag);
			}
		}

		return options;
	}

}
