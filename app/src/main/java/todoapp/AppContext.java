package todoapp;

import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

import todoapp.config.AppConfig;
import todoapp.dao.NoteDao;
import todoapp.dao.NoteTagsDao;
import todoapp.dao.TagDao;
import todoapp.dao.UserDao;
import todoapp.dao.WorkspaceDao;
import todoapp.dao.WorkspaceMembersDao;
import todoapp.pool.ConnectionPool;
import todoapp.pool.ConnectionPoolImpl;
import todoapp.security.password.PasswordPolicy;
import todoapp.security.password.PasswordService;
import todoapp.security.password.Pbkdf2HasherConfig;
import todoapp.security.password.Pbkdf2PasswordHasher;
import todoapp.service.NoteService;
import todoapp.service.TagService;
import todoapp.service.UserService;
import todoapp.service.WorkspaceService;

public record AppContext(ConnectionPool pool, Daos daos, Services services) {
	private static final Logger LOGGER = Logger.getLogger(AppContext.class.getName());

	public record Daos(
			UserDao userDao,
			WorkspaceDao workspaceDao,
			WorkspaceMembersDao workspaceMembersDao,
			NoteDao noteDao,
			TagDao tagDao,
			NoteTagsDao noteTagsDao) {
		public static Daos create(ConnectionPool pool) {
			return new Daos(
					new UserDao(pool),
					new WorkspaceDao(pool),
					new WorkspaceMembersDao(pool),
					new NoteDao(pool),
					new TagDao(pool),
					new NoteTagsDao(pool));
		}
	}

	public record Services(
			UserService userService,
			WorkspaceService workspaceService,
			NoteService noteService,
			TagService tagService) {
		public static Services create(ConnectionPool pool, Daos daos, Pbkdf2HasherConfig hasherCfg) {
			var passwordHasher = new Pbkdf2PasswordHasher(hasherCfg);
			var passwordService = new PasswordService(passwordHasher);
			var passwordPolicy = new PasswordPolicy();
			return new Services(
					new UserService(passwordService, passwordPolicy, daos.userDao),
					new WorkspaceService(pool, daos.workspaceDao, daos.workspaceMembersDao),
					new NoteService(pool, daos.noteDao, daos.workspaceMembersDao),
					new TagService(pool, daos.tagDao, daos.noteTagsDao, daos.noteDao, daos.workspaceMembersDao));
		}
	}

	public static AppContext create(AppConfig cfg) {
		ConnectionPool pool;
		try {
			pool = new ConnectionPoolImpl(cfg.poolConfig());
		} catch (SQLException e) {
			LOGGER.log(Level.SEVERE,
					"Failed to initialize connection pool: server=" + cfg.poolConfig().jdbcUrl().server()
							+ ", port=" + cfg.poolConfig().jdbcUrl().port() + ", db="
							+ cfg.poolConfig().jdbcUrl().databaseName(),
					e);
			throw new IllegalStateException("Failed to initialize ConnectionPool", e);
		}

		LOGGER.log(Level.INFO,
				"Connection pool initialized: server={0}, port={1,number,#}, databaseName={2}, size={3}-{4}",
				new Object[] { cfg.poolConfig().jdbcUrl().server(), cfg.poolConfig().jdbcUrl().port(),
						cfg.poolConfig().jdbcUrl().databaseName(),
						cfg.poolConfig().pool().minSize(), cfg.poolConfig().pool().maxSize() });

		Daos daos = Daos.create(pool);
		Services services = Services.create(pool, daos, cfg.hasherConfig());
		return new AppContext(pool, daos, services);
	}
}
