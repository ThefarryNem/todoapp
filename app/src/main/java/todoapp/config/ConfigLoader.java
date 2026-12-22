package todoapp.config;

import todoapp.persistence.pool.ConnectionPoolConfig.Secrets;

public interface ConfigLoader {
	AppConfig getConfig(Secrets secrets) throws ConfigParseException;

	String source();
}
