package todoapp;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.apache.catalina.LifecycleException;

import jakarta.annotation.Nullable;
import todoapp.config.AppConfig;
import todoapp.config.ConfigParseException;
import todoapp.config.CredentialsLoaderDotenv;
import todoapp.config.TomlConfigLoader;
import todoapp.flags.CliFlagParser;
import todoapp.flags.FlagParseException;
import todoapp.flags.ParsedFlags;
import todoapp.flags.UnexpectedFlagsException;
import todoapp.persistence.initializer.SchemaInitializationException;
import todoapp.persistence.pool.ConnectionPool;
import todoapp.persistence.pool.ConnectionPoolConfig.Secrets;

public final class App {
	private static final Logger LOGGER = Logger.getLogger(App.class.getName());

	public static void main(String[] args) {
		int exitCode = run(args);

		if (exitCode != 0) {
			System.exit(0);
		}
	}

	private static int run(String[] args) {
		var registeredFlags = Arrays.stream(CliOption.values())
				.map(CliOption::toFlag)
				.collect(Collectors.toCollection(ArrayList::new));

		var parser = new CliFlagParser(registeredFlags);

		ParsedFlags flags;
		try {
			flags = parser.parseCliArgs(args);
		} catch (UnexpectedFlagsException e) {
			String unexpectedFlagsStr = String.join(System.lineSeparator(), e.unexpectedFlags());
			System.err.println("Passed unexpected flags:" + System.lineSeparator() + unexpectedFlagsStr);
			System.err.println("Try '--help' for more information");
			return 2;
		} catch (FlagParseException e) {
			System.err.println("Failed to parse flags: " + e.getMessage());
			return 2;
		}

		if (flags.switches().contains(CliOption.HELP.longName())) {
			System.out.println(parser.getHelpString());
			return 0;
		}
		// really odd that java's map returns null of a key isn't present;
		// should really be called tryGet(), and should throw if key isn't present
		@Nullable
		String credentialsFilepath = flags.options().get("secrets");

		var credentialsLoader = new CredentialsLoaderDotenv(credentialsFilepath);

		Secrets secrets;
		try {
			secrets = credentialsLoader
					.getSecrets();
		} catch (ConfigParseException e) {
			if (flags.switches().contains(CliOption.DEBUG.longName())) {
				e.printStackTrace();
			} else {
				System.err.println("Failed to load secrets from file " + credentialsFilepath);
				System.err.println("Reason: " + e.getMessage());
			}
			return 2;
		}

		System.err.println("Database secrets loaded from " + credentialsLoader.source());

		var configLoader = new TomlConfigLoader();

		AppConfig appConfig;
		try {
			appConfig = configLoader.getConfig(secrets);
		} catch (ConfigParseException e) {
			if (flags.switches().contains(CliOption.CONFIG.longName())) {
				e.printStackTrace();
			} else {
				System.err.println("Failed to read configuration:" + e.getMessage());
			}
			return 2;
		}

		System.err.println("Configuration loaded from " + configLoader.source());

		LogBootstrapper.configure();
		System.err.println("Logger configured, stopping logging to stderr");
		LOGGER.info("Logger configured");

		LOGGER.info("Application starting");

		AppContext appContext;
		try {
			appContext = AppContext.create(appConfig, flags);
		} catch (SchemaInitializationException e) {
			LOGGER.log(Level.SEVERE, "Failed to initialize schema", e);
			return 1;
		} catch (SQLException e) {
			if (flags.switches().contains(CliOption.DEBUG.longName())) {
				e.printStackTrace();
			} else {
				LOGGER.log(Level.SEVERE, "Failed to initialize connection pool:", e);
				System.err.println("Failed to initialize connection pool: " + e.getMessage());
			}
			return 1;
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
			return 1;
		}

		return 0;
	}
}
