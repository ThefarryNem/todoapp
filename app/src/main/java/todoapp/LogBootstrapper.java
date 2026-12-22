package todoapp;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.LogManager;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public final class LogBootstrapper {
	private static final String CONFIG_FILENAME_IN_RESOURCES = "/logging.properties";
	// TODO: maybe put some of these values in the config file
	private static final String PROJECT_ROOT_PROPERTY_NAME = "project.root";
	private static final String REPLACED_FILE_PATTERN_DIR = "${dir}";

	private static final int MAX_LOG_SIZE_BEFORE_ROTATION = 1_048_576;
	private static final int MAX_LOG_FILE_COUNT = 5;
	private static boolean APPEND_LOGS_ON_RESTART = false;
	// java.util.logging.FileHandler.pattern = ${logging.dir}/myapp%g.log
	// private static final String FILE_PATTERN_KEY =
	// "java.util.logging.FileHandler.pattern";
	// private static final String FILE_PATTERN = "%s/todoapp%g.log";

	private static boolean configured = false;

	private LogBootstrapper() {
	}

	public static synchronized void configure() {
		if (configured) {
			return;
		}

		var logDirPath = resolveLogDir();
		try {
			Files.createDirectories(logDirPath);
		} catch (IOException e) {
			throw new UncheckedIOException("Failed to create log directory: " + logDirPath, e);
		}

		// java.util.logging.FileHandler does not do ${...} substitution,
		// so we resolve ${logging.dir} ourselves before handing the properties to JUL.
		var props = new Properties();
		try (InputStream in = LogBootstrapper.class.getResourceAsStream(CONFIG_FILENAME_IN_RESOURCES)) {
			if (in == null) {
				throw new IllegalStateException(CONFIG_FILENAME_IN_RESOURCES + " not found on classpath");
			}
			props.load(in);
		} catch (IOException e) {
			throw new UncheckedIOException("Failed to load " + CONFIG_FILENAME_IN_RESOURCES, e);
		}

		var dir = logDirPath.toString();
		for (String key : props.stringPropertyNames()) {
			var value = props.getProperty(key);
			if (value != null && value.contains(REPLACED_FILE_PATTERN_DIR)) {
				props.setProperty(key, value.replace(REPLACED_FILE_PATTERN_DIR, dir));
			}
		}

		// readConfiguration() resets loggers and removes existing handlers,
		// so it must run before any programmatic handler is attached.
		try {
			LogManager.getLogManager().reset();

			var out = new ByteArrayOutputStream();
			props.store(out, "resolved logging.properties");
			LogManager.getLogManager().readConfiguration(
					new ByteArrayInputStream(out.toByteArray()));
		} catch (IOException e) {
			throw new UncheckedIOException("Failed to configure logging", e);
		}

		// Separate size-rotating file for the Tomcat loggers.
		// useParentHandlers=false keeps them out of the app file and the console.
		try {
			var catalinaHandler = new FileHandler(
					logDirPath.resolve("catalina%g.log").toString(),
					MAX_LOG_SIZE_BEFORE_ROTATION, // limit
					MAX_LOG_FILE_COUNT, // count
					APPEND_LOGS_ON_RESTART // append = false -> truncate on restart
			);
			catalinaHandler.setLevel(Level.INFO);
			catalinaHandler.setFormatter(new SimpleFormatter());
			catalinaHandler.setEncoding("UTF-8");

			for (String loggerName : new String[] {
					"org.apache.catalina",
					"org.apache.coyote",
					"org.apache.tomcat"
			}) {
				var logger = Logger.getLogger(loggerName);
				logger.setUseParentHandlers(false);
				logger.addHandler(catalinaHandler);
			}
		} catch (IOException e) {
			throw new UncheckedIOException("Failed to configure Tomcat file handler", e);
		}

		configured = true;
	}

	private static Path resolveLogDir() {
		String projectRoot = System.getProperty(PROJECT_ROOT_PROPERTY_NAME);
		Path base = (projectRoot != null && !projectRoot.isBlank())
				? Path.of(projectRoot)
				: Path.of(System.getProperty("user.dir"));
		return base.resolve("build").resolve("logs").toAbsolutePath();
	}
}
