package todoapp;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.LogManager;

public final class LogBootstrapper {

	private static final String CONFIG_FILENAME_IN_RESOURCES = "/logging.properties";
	private static final String PROJECT_ROOT_PROPERTY_NAME = "project.root";
	private static final String LOGGING_DIR_PROPERTY_NAME = "logging.dir";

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

		// Injected so logging.properties can reference ${logging.dir}
		System.setProperty(LOGGING_DIR_PROPERTY_NAME, logDirPath.toString());

		try (InputStream in = LogBootstrapper.class.getResourceAsStream(CONFIG_FILENAME_IN_RESOURCES)) {
			if (in == null) {
				throw new IllegalStateException(CONFIG_FILENAME_IN_RESOURCES + " not found on classpath");
			}
			LogManager.getLogManager().reset();
			LogManager.getLogManager().readConfiguration(in);
		} catch (IOException e) {
			throw new UncheckedIOException("Failed to load " + CONFIG_FILENAME_IN_RESOURCES, e);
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
