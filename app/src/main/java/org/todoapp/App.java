package org.todoapp;

import java.io.IOException;
import java.sql.*;

import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;
import org.todoapp.pool.ConnectionPool;
import org.todoapp.pool.ConnectionPoolImpl;

import jakarta.annotation.Nullable;

public final class App {
	private static final String configFilePath = "./.env";

	public static void main(String[] args) throws Exception {
		var app = new App();

		var connectionPool = app.initConnectionPool();
		var appContext = new AppContext(connectionPool);

		app.initTomcat();
	}

	@Nullable
	private EnvParser parseConfig(String filename) {
		EnvParser envParser = null;
		try {
			envParser = new EnvParser(filename);
		} catch (IOException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} finally {
			return envParser;
		}
	}

	private ConnectionPool initConnectionPool() throws SQLException {
		var envParser = parseConfig(configFilePath);
		var url = envParser.getEnv("db_url");
		var user = envParser.getEnv("db_username");
		var password = envParser.getEnv("db_password");

		return new ConnectionPoolImpl(url, user, password);

	}

	private void initTomcat() throws LifecycleException {
		var tomcat = new Tomcat();
		tomcat.setPort(8080);
		var ctx = tomcat.addContext("", null);
		Tomcat.addServlet(ctx, "hello", new HelloServlet());
		ctx.addServletMapping("/hello", "hello");
		tomcat.start();
		tomcat.getServer().await();
	}
}
