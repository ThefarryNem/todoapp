package todoapp;

import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.sql.DataSource;

import todoapp.config.AppConfig;
import todoapp.persistence.initializer.SchemaInitializer;
import todoapp.persistence.initializer.SchemaInitializerConfig;
import todoapp.persistence.note.NoteDao;
import todoapp.persistence.note.NoteTagsDao;
import todoapp.persistence.pool.ConnectionPoolConfig;
import todoapp.persistence.pool.ConnectionPoolImpl;
import todoapp.persistence.seeder.DataSeeder;
import todoapp.persistence.tag.TagDao;
import todoapp.persistence.transaction.TransactionManager;
import todoapp.persistence.user.UserDao;
import todoapp.persistence.workspace.WorkspaceDao;
import todoapp.persistence.workspace.member.WorkspaceMembersDao;
import todoapp.security.password.PasswordPolicy;
import todoapp.security.password.PasswordService;
import todoapp.security.password.Pbkdf2HasherConfig;
import todoapp.security.password.Pbkdf2PasswordHasher;
import todoapp.service.authorization.WorkspaceAuthorizationService;
import todoapp.service.note.NoteService;
import todoapp.service.tag.TagService;
import todoapp.service.user.UserService;
import todoapp.service.workspace.WorkspaceService;

public record AppContext(Persistence persistence, Daos daos, Services services) {

	public record Persistence(DataSource dataSource, TransactionManager transactionManager,
			SchemaInitializer schemaInitializer) {
		private static final Logger LOGGER = Logger.getLogger(Persistence.class.getName());

		public static Persistence create(ConnectionPoolConfig poolCfg,
				SchemaInitializerConfig schemaInitializerConfig) {
			DataSource dataSource;
			try {
				dataSource = new ConnectionPoolImpl(poolCfg);
			} catch (SQLException e) {
				LOGGER.log(Level.SEVERE,
						"Failed to initialize connection pool: server=" + poolCfg.jdbcUrl().server()
								+ ", port=" + poolCfg.jdbcUrl().port() + ", db="
								+ poolCfg.jdbcUrl().databaseName(),
						e);
				throw new IllegalStateException("Failed to initialize ConnectionPool", e);
			}

			LOGGER.log(Level.INFO,
					"Connection pool initialized: server={0}, port={1,number,#}, databaseName={2}, size={3}-{4}",
					new Object[] { poolCfg.jdbcUrl().server(), poolCfg.jdbcUrl().port(),
							poolCfg.jdbcUrl().databaseName(),
							poolCfg.pool().minSize(), poolCfg.pool().maxSize() });

			var schemaInitializer = new SchemaInitializer(dataSource, schemaInitializerConfig);
			schemaInitializer.initialize();

			return new Persistence(
					dataSource,
					new TransactionManager(dataSource),
					schemaInitializer);
		}
	}

	public record Daos(
			UserDao userDao,
			WorkspaceDao workspaceDao,
			WorkspaceMembersDao workspaceMembersDao,
			NoteDao noteDao,
			TagDao tagDao,
			NoteTagsDao noteTagsDao) {
		public static Daos create() {
			return new Daos(
					new UserDao(),
					new WorkspaceDao(),
					new WorkspaceMembersDao(),
					new NoteDao(),
					new TagDao(),
					new NoteTagsDao());
		}
	}

	public record Services(
			UserService userService,
			WorkspaceService workspaceService,
			NoteService noteService,
			TagService tagService,
			WorkspaceAuthorizationService workspaceAuthorizationService) {
		public static Services create(TransactionManager transactionManager, Daos daos, Pbkdf2HasherConfig hasherCfg) {
			var passwordHasher = new Pbkdf2PasswordHasher(hasherCfg);
			var passwordService = new PasswordService(passwordHasher);
			var passwordPolicy = new PasswordPolicy();

			var workspaceAuthorizationService = new WorkspaceAuthorizationService(daos.workspaceMembersDao);

			return new Services(
					new UserService(passwordService, passwordPolicy, daos.userDao, transactionManager),
					new WorkspaceService(transactionManager, daos.workspaceDao, daos.workspaceMembersDao,
							workspaceAuthorizationService),
					new NoteService(transactionManager, daos.noteDao, workspaceAuthorizationService),
					new TagService(transactionManager, daos.tagDao, daos.noteTagsDao, daos.noteDao,
							workspaceAuthorizationService),
					workspaceAuthorizationService);
		}
	}

	public static AppContext create(AppConfig cfg) {
		var persistence = Persistence.create(cfg.poolConfig(), cfg.schemaInitializerConfig());
		var daos = Daos.create();
		var services = Services.create(persistence.transactionManager, daos, cfg.hasherConfig());

		var seeder = new DataSeeder(services, cfg.schemaInitializerConfig());
		seeder.seed();

		return new AppContext(persistence, daos, services);
	}
}
