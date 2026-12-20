package todoapp.config;

import todoapp.TomcatConfig;
import todoapp.persistence.initializer.SchemaInitializerConfig;
import todoapp.persistence.pool.ConnectionPoolConfig;
import todoapp.security.password.Pbkdf2HasherConfig;

public record AppConfig(
		ConnectionPoolConfig poolConfig,
		SchemaInitializerConfig schemaInitializerConfig,
		Pbkdf2HasherConfig hasherConfig,
		TomcatConfig tomcatConfig) {
}
