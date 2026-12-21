package todoapp.config;

import todoapp.persistence.pool.ConnectionPoolConfig.Secrets;

public interface CredentialsLoader {
	Secrets getSecrets();

	String source();
}
