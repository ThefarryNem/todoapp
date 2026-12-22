package todoapp.config;

import todoapp.persistence.pool.ConnectionPoolConfig.Secrets;

public interface CredentialsLoader {
	Secrets getSecrets() throws ConfigParseException;

	String source();
}
