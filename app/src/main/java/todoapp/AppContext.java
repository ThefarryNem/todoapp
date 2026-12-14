package todoapp;

import java.sql.SQLException;

import todoapp.config.AppConfig;
import todoapp.dao.NoteDao;
import todoapp.dao.NoteTagsDao;
import todoapp.dao.TagDao;
import todoapp.dao.UserDao;
import todoapp.dao.WorkspaceDao;
import todoapp.dao.WorkspaceMembersDao;
import todoapp.pool.ConnectionPool;
import todoapp.pool.ConnectionPoolImpl;
import todoapp.security.password.PasswordService;
import todoapp.security.password.Pbkdf2HasherConfig;
import todoapp.security.password.Pbkdf2PasswordHasher;
import todoapp.service.NoteService;
import todoapp.service.TagService;
import todoapp.service.UserService;
import todoapp.service.WorkspaceService;

public record AppContext(ConnectionPool pool, Daos daos, Services services) {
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
			return new Services(
					new UserService(passwordService, daos.userDao),
					new WorkspaceService(pool, daos.workspaceDao, daos.workspaceMembersDao),
					new NoteService(pool, daos.noteDao, daos.workspaceMembersDao),
					new TagService(pool, daos.tagDao, daos.noteTagsDao, daos.noteDao, daos.workspaceMembersDao));
		}
	}

	public static AppContext create(AppConfig cfg) {
		ConnectionPool pool;
		try {
			pool = new ConnectionPoolImpl(cfg.conpConf());
		} catch (SQLException e) {
			throw new IllegalStateException("Failed to initialize ConnectionPool", e);
		}

		Daos daos = Daos.create(pool);
		Services services = Services.create(pool, daos, cfg.hasherConfig());
		return new AppContext(pool, daos, services);
	}
}
