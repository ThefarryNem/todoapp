package todoapp.service;

import todoapp.Dtos.Notes.NoteResponseDto;
import todoapp.Dtos.Tags.AddTagToNoteDto;
import todoapp.Dtos.Tags.CreateTagRequestDto;
import todoapp.Dtos.Tags.RemoveTagFromNoteDto;
import todoapp.Dtos.Tags.TagResponseDto;
import todoapp.Dtos.Tags.UpdateNoteTagsDto;
import todoapp.Dtos.Workspaces.Role;
import todoapp.dao.NoteDao;
import todoapp.dao.NoteTagsDao;
import todoapp.dao.TagDao;
import todoapp.dao.WorkspaceMembersDao;
import todoapp.pool.ConnectionPool;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public final class TagService {
	private static final int MAX_TAG_NAME_LENGTH = 32;

	private final ConnectionPool connectionPool;
	private final int timeoutMs;
	private final TagDao tagDao;
	private final NoteTagsDao noteTagsDao;
	private final NoteDao noteDao;
	private final WorkspaceMembersDao workspaceMemberDao;

	public TagService(
			ConnectionPool connectionPool,
			int timeoutMs,
			TagDao tagDao,
			NoteTagsDao noteTagsDao,
			NoteDao noteDao,
			WorkspaceMembersDao workspaceMemberDao) {
		this.connectionPool = connectionPool;
		this.timeoutMs = timeoutMs;
		this.tagDao = tagDao;
		this.noteTagsDao = noteTagsDao;
		this.noteDao = noteDao;
		this.workspaceMemberDao = workspaceMemberDao;
	}

	// --- Writes: editor or admin ---

	/**
	 * Creates a tag in the given workspace, or returns the existing tag with
	 * the same name (the underlying INSERT ... ON CONFLICT DO UPDATE is
	 * idempotent on (workspace_id, tag_name)).
	 */
	public TagResponseDto createTag(long userId, CreateTagRequestDto request)
			throws SQLException, InterruptedException {
		long workspaceId = request.workspaceId();
		String tagName = normalizeTagName(request.tagName());
		CreateTagRequestDto sanitized = new CreateTagRequestDto(workspaceId, tagName);

		try (var connection = connectionPool.getConnection(timeoutMs)) {
			requireEditor(connection, workspaceId, userId);
			return tagDao.create(connection, sanitized);
		}
	}

	public void deleteTag(long workspaceId, long tagId, long userId)
			throws SQLException, InterruptedException {
		try (var connection = connectionPool.getConnection(timeoutMs)) {
			requireEditor(connection, workspaceId, userId);

			if (!tagDao.deleteTag(connection, workspaceId, tagId)) {
				throw new IllegalStateException(
						"Tag " + tagId + " not found in workspace " + workspaceId);
			}
		}
	}

	public void addTagToNote(long userId, AddTagToNoteDto request)
			throws SQLException, InterruptedException {
		try (var connection = connectionPool.getConnection(timeoutMs)) {
			requireEditor(connection, request.workspaceId(), userId);

			boolean added = noteTagsDao.add(
					connection, request.workspaceId(), request.noteId(), request.tagId());
			if (!added) {
				// Either the note/tag aren't in this workspace, or the link
				// already exists — the DAO can't distinguish.
				throw new IllegalStateException(
						"Tag " + request.tagId() + " is already linked to note "
								+ request.noteId()
								+ ", or one of them is not in workspace " + request.workspaceId());
			}
		}
	}

	public void removeTagFromNote(long userId, RemoveTagFromNoteDto request)
			throws SQLException, InterruptedException {
		try (var connection = connectionPool.getConnection(timeoutMs)) {
			requireEditor(connection, request.workspaceId(), userId);

			if (!noteTagsDao.remove(connection, request.noteId(), request.tagId())) {
				throw new IllegalStateException(
						"Tag " + request.tagId() + " is not linked to note " + request.noteId());
			}
		}
	}

	/**
	 * Replaces the entire tag set on a note. All supplied tag ids and the
	 * note must belong to the supplied workspace. Pass an empty list to
	 * clear all tags.
	 */
	public void setNoteTags(long userId, UpdateNoteTagsDto request)
			throws SQLException, InterruptedException {
		try (var connection = connectionPool.getConnection(timeoutMs)) {
			connection.setAutoCommit(false);

			try {
				requireEditor(connection, request.workspaceId(), userId);

				noteTagsDao.replaceForNote(
						connection,
						request.workspaceId(),
						request.noteId(),
						request.newTagIds());

				connection.commit();
			} catch (SQLException | RuntimeException e) {
				rollbackQuietly(connection, e);
				throw e;
			}
		}
	}

	// --- Reads: any member ---

	public List<TagResponseDto> listTagsInWorkspace(long workspaceId, long userId)
			throws SQLException, InterruptedException {
		requireMember(workspaceId, userId);
		return tagDao.findByWorkspaceId(workspaceId);
	}

	public List<TagResponseDto> getTagsForNote(long noteId, long userId)
			throws SQLException, InterruptedException {
		NoteResponseDto note = noteDao.findById(noteId)
				.orElseThrow(() -> new IllegalStateException("Note " + noteId + " not found"));
		requireMember(note.workspaceId(), userId);
		return tagDao.findByNoteId(noteId);
	}

	// --- Helpers ---

	private static String normalizeTagName(String raw) {
		if (raw == null) {
			throw new IllegalArgumentException("Tag name is required");
		}
		String trimmed = raw.trim();
		if (trimmed.isEmpty()) {
			throw new IllegalArgumentException("Tag name must not be blank");
		}
		if (trimmed.length() > MAX_TAG_NAME_LENGTH) {
			throw new IllegalArgumentException(
					"Tag name must be at most " + MAX_TAG_NAME_LENGTH + " characters");
		}
		return trimmed;
	}

	private void requireMember(long workspaceId, long userId)
			throws SQLException, InterruptedException {
		try (var connection = connectionPool.getConnection(timeoutMs)) {
			if (workspaceMemberDao.getUserRole(connection, workspaceId, userId).isEmpty()) {
				throw new SecurityException(
						"User " + userId + " is not a member of workspace " + workspaceId);
			}
		}
	}

	private void requireEditor(Connection connection, long workspaceId, long userId)
			throws SQLException {
		Role role = workspaceMemberDao.getUserRole(connection, workspaceId, userId)
				.orElseThrow(() -> new SecurityException(
						"User " + userId + " is not a member of workspace " + workspaceId));

		if (role == Role.read_only) {
			throw new SecurityException(
					"User " + userId + " has read-only access to workspace " + workspaceId);
		}
	}

	private static void rollbackQuietly(Connection connection, Exception cause) {
		try {
			connection.rollback();
		} catch (SQLException rollbackError) {
			cause.addSuppressed(rollbackError);
		}
	}
}
