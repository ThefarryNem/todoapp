package todoapp;

import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.catalina.LifecycleException;

import todoapp.config.ConfigLoader;
import todoapp.config.TomlConfigLoader;
import todoapp.persistence.initializer.SchemaInitializationException;
import todoapp.persistence.pool.ConnectionPool;

public final class App {

	private static final Logger LOGGER = Logger.getLogger(App.class.getName());

	public static void main(String[] args) {
		LogBootstrapper.configure();

		LOGGER.info("Application starting");

		ConfigLoader configLoader = new TomlConfigLoader();
		var appConfig = configLoader.getConfig();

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
}
