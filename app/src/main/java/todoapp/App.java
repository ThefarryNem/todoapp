package todoapp;

import org.apache.catalina.LifecycleException;

import todoapp.config.TomlConfigLoader;

public final class App {
	private static final String configFilePath = "./config.toml";

	public static void main(String[] args) {
		var appConfig = new TomlConfigLoader(configFilePath).getConfig();
		var appContext = AppContext.create(appConfig);

		try {
			TomcatBootstrapper.initTomcat(appContext);
		} catch (LifecycleException e) {
			// TODO: log
			e.printStackTrace();
			return;
		}
	}
}
