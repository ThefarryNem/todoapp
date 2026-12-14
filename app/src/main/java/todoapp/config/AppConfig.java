package todoapp.config;

import todoapp.pool.ConnectionPoolConfig;
import todoapp.security.password.Pbkdf2HasherConfig;

public record AppConfig(ConnectionPoolConfig conpConf, Pbkdf2HasherConfig hasherConfig) {
}
