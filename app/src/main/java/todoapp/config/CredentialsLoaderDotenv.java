package todoapp.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.logging.Logger;

import io.github.cdimascio.dotenv.Dotenv;
import jakarta.annotation.Nullable;
import todoapp.persistence.pool.ConnectionPoolConfig.Secrets;

public class CredentialsLoaderDotenv implements CredentialsLoader {
	private @Nullable String dotenvFilepath;

	private boolean readFromEnvironmentVariables;

	public CredentialsLoaderDotenv(@Nullable String dotenvFilepath) {
		this.dotenvFilepath = dotenvFilepath;
	}

	public Secrets getSecrets() throws ConfigParseException {
		var dotenv = getDotenv(dotenvFilepath);

		var username = dotenv.get("db_username");
		if (username == null) {
			throw new ConfigParseException("Failed to load db_username from " + source());
		}

		var password = dotenv.get("db_password");
		if (password == null) {
			throw new ConfigParseException("Failed to load db_password from " + source());
		}

		return new Secrets(username, password);
	};

	private Dotenv getDotenv(@Nullable String filepath) {
		Path envFilePath = filepath != null
				? Path.of(filepath).toAbsolutePath().normalize()
				: Optional.ofNullable(System.getProperty("project.root"))
						.map(Path::of)
						.orElse(Path.of("."))
						.resolve(".env")
						.toAbsolutePath()
						.normalize();

		readFromEnvironmentVariables = !Files.exists(envFilePath);
		if (!readFromEnvironmentVariables) {
			dotenvFilepath = envFilePath.toString();
		}
		return Dotenv.configure()
				.directory(envFilePath.getParent().toString())
				.filename(envFilePath.getFileName().toString())
				.load();
	}

	public String source() {
		if (readFromEnvironmentVariables) {
			return "environment variables";
		}

		return dotenvFilepath;
	}
}
