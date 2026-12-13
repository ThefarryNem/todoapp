package todoapp;

import todoapp.dao.*;
import todoapp.pool.ConnectionPool;
import todoapp.service.*;

public record AppContext(ConnectionPool ConnectionPool, Daos daos, Services services) {
	public record Daos(
			UserDao userDao,
			WorkspaceDao workspaceDao,
			WorkspaceMembersDao workspaceMembersDao,
			NoteDao noteDao,
			TagDao tagDao,
			NoteTagsDao noteTagsDao) {
	}

	public record Services(
			PasswordHasher passwordHasher,
			UserService userService,
			WorkspaceService workspaceService,
			NoteService noteService,
			TagService tagService) {
	}
}
