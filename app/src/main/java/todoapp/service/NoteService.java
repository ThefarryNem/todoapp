package todoapp.service;

import todoapp.Dtos.Notes.*;
import todoapp.Dtos.Workspaces.Role;
import todoapp.dao.NoteDao;
import todoapp.dao.WorkspaceMembersDao;
import todoapp.pool.ConnectionPool;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public final class NoteService {
	private final ConnectionPool connectionPool;
	private final int timeoutMs;

	private final NoteDao noteDao;
	private final WorkspaceMembersDao workspaceMemberDao;

	public NoteService(
			ConnectionPool connectionPool,
			int timeoutMs,
			NoteDao noteDao,
			WorkspaceMembersDao workspaceMemberDao) {
		this.connectionPool = connectionPool;
		this.timeoutMs = timeoutMs;
		this.noteDao = noteDao;
		this.workspaceMemberDao = workspaceMemberDao;
	}

	public List<NoteResponseDto> listNotes(long workspaceId, long requestingUserId)
			throws SQLException, InterruptedException {
		throwIfNotMember(workspaceId, requestingUserId);
		return noteDao.findByWorkspaceId(workspaceId);
	}

	public NoteResponseDto getNote(long noteId, long requestingUserId)
			throws SQLException, InterruptedException {
		NoteResponseDto note = noteDao.findById(noteId)
				.orElseThrow(() -> new IllegalStateException("Note " + noteId + " not found"));

		throwIfNotMember(note.workspaceId(), requestingUserId);
		return note;
	}

	public NoteResponseDto createNote(
			long workspaceId,
			CreateNoteRequestDto request) throws SQLException, InterruptedException {
		throwIfNotEditor(workspaceId, request.createdById());

		try (var connection = connectionPool.getConnection(timeoutMs)) {
			return noteDao.create(connection, workspaceId, request);
		}
	}

	public NoteResponseDto updateNote(
			long noteId,
			long requestingUserId,
			UpdateNoteRequestDto request) throws SQLException, InterruptedException {
		NoteResponseDto existing = noteDao.findById(noteId)
				.orElseThrow(() -> new IllegalStateException("Note " + noteId + " not found"));

		throwIfNotEditor(existing.workspaceId(), requestingUserId);

		// Ignore any updatedById supplied by the caller; the acting user is the editor.
		UpdateNoteRequestDto sanitized = new UpdateNoteRequestDto(
				request.title(),
				request.body(),
				request.description(),
				request.deadline(),
				request.priority(),
				request.status(),
				requestingUserId);

		try (var connection = connectionPool.getConnection(timeoutMs)) {
			return noteDao.update(connection, noteId, sanitized)
					.orElseThrow(() -> new IllegalStateException("Note " + noteId + " not found"));
		}
	}

	public void deleteNote(long noteId, long requestingUserId)
			throws SQLException, InterruptedException {
		NoteResponseDto existing = noteDao.findById(noteId)
				.orElseThrow(() -> new IllegalStateException("Note " + noteId + " not found"));

		throwIfNotEditor(existing.workspaceId(), requestingUserId);

		try (var connection = connectionPool.getConnection(timeoutMs)) {
			if (!noteDao.delete(connection, noteId)) {
				throw new IllegalStateException("Note " + noteId + " not found");
			}
		}
	}

	// --- Authorization helpers ---

	private void throwIfNotMember(long workspaceId, long userId)
			throws SQLException, InterruptedException {
		try (var connection = connectionPool.getConnection(timeoutMs)) {
			Optional<Role> role = workspaceMemberDao.getUserRole(connection, workspaceId, userId);
			if (role.isEmpty()) {
				throw new SecurityException(
						"User " + userId + " is not a member of workspace " + workspaceId);
			}
		}
	}

	private void throwIfNotEditor(long workspaceId, long userId)
			throws SQLException, InterruptedException {
		try (var connection = connectionPool.getConnection(timeoutMs)) {
			Role role = workspaceMemberDao.getUserRole(connection, workspaceId, userId)
					.orElseThrow(() -> new SecurityException(
							"User " + userId + " is not a member of workspace " + workspaceId));

			if (role == Role.read_only) {
				throw new SecurityException(
						"User " + userId + " has read-only access to workspace " + workspaceId);
			}
		}
	}
}
