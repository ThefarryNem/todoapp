package todoapp.config;

import todoapp.TomcatConfig;
import todoapp.pool.ConnectionPoolConfig;
import todoapp.security.password.Pbkdf2HasherConfig;

public record AppConfig(ConnectionPoolConfig poolConfig, Pbkdf2HasherConfig hasherConfig, TomcatConfig tomcatConfig) {
}
