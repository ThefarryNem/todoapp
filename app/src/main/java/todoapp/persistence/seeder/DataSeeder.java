package todoapp.persistence.seeder;

import java.time.Instant;
import java.util.logging.Level;
import java.util.logging.Logger;

import todoapp.AppContext.Services;
import todoapp.domain.note.Note;
import todoapp.domain.note.Priority;
import todoapp.domain.note.Status;
import todoapp.domain.workspace.WorkspaceName;
import todoapp.domain.workspace.member.Role;
import todoapp.persistence.initializer.SchemaInitializationException;
import todoapp.persistence.initializer.SchemaInitializerConfig;
import todoapp.service.note.NoteCommands;
import todoapp.service.user.UserCommands;
import todoapp.service.workspace.WorkspaceCommands;

public final class DataSeeder {
	private static final Logger LOGGER = Logger.getLogger(DataSeeder.class.getName());

	private static final String DEMO_EMAIL = "alice@example.com";
	private static final String DEMO_PASSWORD = "Password123!";

	private final Services services;

	private final SchemaInitializerConfig cfg;

	public DataSeeder(Services services, SchemaInitializerConfig cfg) {
		this.services = services;
		this.cfg = cfg;
	}

	public void seed() {
		if (!cfg.populate()) {
			LOGGER.info("Not seeding the database: disabled by config");
			return;
		}
		try {
			if (userExists(DEMO_EMAIL)) {
				if (cfg.populate()) {
					LOGGER.warning("Not seeding the database: already seeded, although enabled by config");
				} else {
					LOGGER.info("Not seeding the database: already seeded");
				}
				return;
			}

			long aliceId = createUser("alice@example.com", DEMO_PASSWORD);
			long bobId = createUser("bob@example.com", DEMO_PASSWORD);
			long carolId = createUser("carol@example.com", DEMO_PASSWORD);

			long schoolId = createWorkspace(aliceId, "school");
			long personalId = createWorkspace(aliceId, "personal");
			long workId = createWorkspace(bobId, "work");

			// Memberships: bob is editor on alice's 'school',
			// alice is admin on bob's 'work'.
			addMember(schoolId, bobId, aliceId, Role.EDITOR);
			addMember(workId, aliceId, bobId, Role.ADMIN);

			// Notes on alice's 'school' workspace.
			createNote(schoolId, aliceId,
					"Coursework plan",
					"Sprint 1: schema and DAOs\nSprint 2: servlets and JSPs\nSprint 3: tests",
					"Outline of the three sprints",
					Instant.now().plusSeconds(14L * 24 * 60 * 60),
					Priority.HIGH, Status.IN_PROGRESS);

			createNote(schoolId, aliceId,
					"Exam dates",
					"Monday: math\nWednesday: physics",
					null, null,
					Priority.MEDIUM, Status.NOT_STARTED);

			// Note on alice's 'personal' workspace.
			createNote(personalId, aliceId,
					"Groceries",
					"milk, eggs, bread",
					null, null,
					Priority.LOW, Status.NOT_STARTED);

			// carol is intentionally not a member of any workspace — useful
			// for exercising the "not a member" rejection path.
			LOGGER.log(Level.INFO, "Demo data seeded: alice={0}, bob={1}, carol={2}",
					new Object[] { aliceId, bobId, carolId });

		} catch (Exception e) {
			throw new SchemaInitializationException("Failed to seed demo data", e);
		}
	}

	private boolean userExists(String email) throws Exception {
		return services.userService().findByEmail(email).isPresent();
	}

	private long createUser(String email, String password) throws Exception {
		var user = services.userService()
				.registerUser(new UserCommands.Register(email, password));
		return user.id();
	}

	private long createWorkspace(long ownerId, String name) throws Exception {
		var workspaceName = new WorkspaceName(name);
		var command = new WorkspaceCommands.Create(workspaceName);
		var workspace = services.workspaceService().createWorkspace(command, ownerId);
		return workspace.id();
	}

	private void addMember(long workspaceId, long userId, long actorId, Role role) throws Exception {
		var command = new WorkspaceCommands.AddMember(workspaceId, userId, role);
		services.workspaceService().addMember(command, actorId);
	}

	private Note createNote(long workspaceId, long actorId,
			String title, String body, String description,
			Instant deadline, Priority priority, Status status)
			throws Exception {
		var command = new NoteCommands.Create(
				workspaceId,
				title,
				body,
				description,
				deadline,
				priority,
				status,
				actorId);
		return services.noteService().createNote(command);
	}
}
