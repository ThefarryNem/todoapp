package todoapp;

import java.io.File;
import java.io.IOException;
import java.nio.file.Paths;
import java.sql.SQLException;

import org.tomlj.*;
import io.github.cdimascio.dotenv.Dotenv;

import org.apache.catalina.Context;
import org.apache.catalina.LifecycleException;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.webresources.DirResourceSet;
import org.apache.catalina.webresources.StandardRoot;

import todoapp.pool.ConnectionPool;
import todoapp.pool.ConnectionPoolConfig;
import todoapp.pool.ConnectionPoolImpl;
import todoapp.dao.*;
import todoapp.service.*;

public final class App {
	private static final String configFilePath = "./config.toml";

	public static void main(String[] args) {
		var filepath = Paths.get(configFilePath);
		TomlParseResult tomlResult;
		try {
			tomlResult = Toml.parse(filepath);
		} catch (IOException e) {
			// TODO: Auto-generated catch block
			e.printStackTrace();
			return;
		}

		if (tomlResult.errors().size() > 0) {
			// TODO: log errors
			return;
		}

		var envFilepath = tomlResult.getString("env.filepath");
		var envFile = new File(envFilepath);
		var dotenv = Dotenv.configure()
				.directory(envFile.getParent())
				.filename(envFile.getName())
				.load();

		// creating connection pool config
		var server = tomlResult.getString("database.server");
		var port = tomlResult.getLong("database.port");
		var dbName = tomlResult.getString("database.name");

		var jdbcUrl = String.format("jdbc:postgresql://%s:%d/%s", server, port, dbName);
		var dbUsername = dotenv.get("db_username");
		var dbPassword = dotenv.get("db_password");
		var initialPoolSize = tomlResult.getLong("database.initial_pool_size")
				.intValue();
		var maxPoolSize = tomlResult.getLong("database.max_pool_size").intValue();
		var connectionValidationTimeoutSeconds = tomlResult.getLong("database.connection_validation_timeout_seconds")
				.intValue();
		var connectionIdleThresholdMillis = tomlResult.getLong("database.connection_idle_threshold_millis");
		var connectionMaxLifetimeMillis = tomlResult.getLong("database.connection_max_lifetime_millis");

		var connectionPoolConfig = new ConnectionPoolConfig(
				jdbcUrl, dbUsername, dbPassword, initialPoolSize, maxPoolSize, connectionValidationTimeoutSeconds,
				connectionIdleThresholdMillis, connectionMaxLifetimeMillis);

		// creating connection pool
		ConnectionPool connectionPool;
		try {
			connectionPool = new ConnectionPoolImpl(connectionPoolConfig);
		} catch (SQLException e) {
			// TODO: Auto-generated catch block
			e.printStackTrace();
			return;
		}

		int connectionTimeoutMillis = tomlResult.getLong("connection.default_timeout_millis")
				.intValue();

		var userDao = new UserDao(connectionPool, connectionTimeoutMillis);
		var workspaceDao = new WorkspaceDao(connectionPool, connectionTimeoutMillis);
		var workspaceMembersDao = new WorkspaceMembersDao(connectionPool, connectionTimeoutMillis);
		var noteDao = new NoteDao(connectionPool, connectionTimeoutMillis);
		var tagDao = new TagDao(connectionPool, connectionTimeoutMillis);
		var noteTagsDao = new NoteTagsDao(connectionPool, connectionTimeoutMillis);

		var passwordHasher = new PasswordHasher();
		var userService = new UserService(passwordHasher, userDao);
		var workspaceService = new WorkspaceService(
				connectionPool,
				connectionTimeoutMillis,
				workspaceDao,
				workspaceMembersDao);

		var noteService = new NoteService(
				connectionPool,
				connectionTimeoutMillis,
				noteDao,
				workspaceMembersDao);

		var tagService = new TagService(
				connectionPool,
				connectionTimeoutMillis,
				tagDao,
				noteTagsDao,
				noteDao,
				workspaceMembersDao);

		var appContext = new AppContext(connectionPool,
				new AppContext.Daos(
						userDao,
						workspaceDao,
						workspaceMembersDao,
						noteDao,
						tagDao,
						noteTagsDao),
				new AppContext.Services(
						passwordHasher,
						userService,
						workspaceService,
						noteService,
						tagService));
		try {
			initTomcat(appContext);
		} catch (LifecycleException e) {
			// TODO: Auto-generated catch block
			e.printStackTrace();
			return;
		}
	}

	private static void initTomcat(AppContext appContext) throws LifecycleException {
		var tomcat = new Tomcat();
		tomcat.setPort(8080);

		var webappDirectory = new File("src/main/webapp").getAbsolutePath();
		Context ctx = tomcat.addWebapp("", webappDirectory);

		var classesDirectory = new File("build/classes/java/main");
		var resourcesRoot = new StandardRoot(ctx);
		resourcesRoot.addPreResources(new DirResourceSet(
				resourcesRoot,
				"/WEB-INF/classes",
				classesDirectory.getAbsolutePath(),
				"/"));
		ctx.setResources(resourcesRoot);

		// 1. Set the webapp class loader to the current thread's class loader
		ctx.setParentClassLoader(Thread.currentThread().getContextClassLoader());

		// 2. Enable annotation scanning by adding the ContextConfig listener
		ctx.addApplicationListener("org.apache.catalina.startup.ContextConfig");
		// Tell Tomcat to not look for a web.xml file
		ctx.addParameter("org.apache.catalina.startup.ContextConfig.webXml", "");

		tomcat.getConnector(); // Create the default connector
		tomcat.start();
		tomcat.getServer().await();
	}
}
