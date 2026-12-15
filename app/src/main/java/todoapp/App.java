package todoapp;

import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.catalina.LifecycleException;

import todoapp.config.ConfigLoader;
import todoapp.config.TomlConfigLoader;

public final class App {

	private static final Logger LOGGER = Logger.getLogger(App.class.getName());

	public static void main(String[] args) {
		LogBootstrapper.configure();

		LOGGER.info("Application starting");

		ConfigLoader configLoader = new TomlConfigLoader();
		var appConfig = configLoader.getConfig();

		LOGGER.log(Level.INFO, "Configuration loaded from {0}", configLoader.source());

		var appContext = AppContext.create(appConfig);

		try {
			TomcatBootstrapper.initTomcat(appContext, appConfig.tomcatConfig());
		} catch (LifecycleException e) {
			try {
				appContext.pool().close();
			} catch (Exception closeEx) {
				LOGGER.log(Level.WARNING, "Failed to close connection pool during shutdown", closeEx);
			}
			System.exit(1);
		}
	}
}
