package todoapp.service.note;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import todoapp.domain.note.Note;
import todoapp.domain.note.NoteSortDirection;
import todoapp.domain.note.NoteSortField;
import todoapp.persistence.note.NoteDao;
import todoapp.persistence.note.NoteData;
import todoapp.persistence.note.NoteEntity;
import todoapp.persistence.transaction.TransactionException;
import todoapp.persistence.transaction.TransactionManager;
import todoapp.service.authorization.WorkspaceAuthorizationException;
import todoapp.service.authorization.WorkspaceAuthorizationService;
import todoapp.service.authorization.WorkspaceMembershipRequiredException;
import todoapp.service.note.NoteNotFoundException;

public final class NoteService {
	private final TransactionManager transactionManager;

	private final NoteDao noteDao;

	private final WorkspaceAuthorizationService authorizationService;

	public NoteService(
			TransactionManager transactionManager,
			NoteDao noteDao,
			WorkspaceAuthorizationService authorizationService) {
		this.transactionManager = transactionManager;
		this.noteDao = noteDao;
		this.authorizationService = authorizationService;
	}

	public List<Note> listNotes(long workspaceId, long actorId)
			throws WorkspaceMembershipRequiredException, TransactionException {
		return listNotes(
				workspaceId,
				actorId,
				NoteSortField.PRIORITY,
				NoteSortDirection.DESCENDING);
	}

	public List<Note> listNotes(
			long workspaceId,
			long actorId,
			NoteSortField sortBy,
			NoteSortDirection dir)
			throws WorkspaceMembershipRequiredException, TransactionException {
		return transactionManager
				.<List<Note>, WorkspaceMembershipRequiredException>inTransaction(connection -> {
					authorizationService.requireMember(connection, workspaceId, actorId);

					return noteDao.findByWorkspaceId(connection, workspaceId, sortBy, dir)
							.stream()
							.map(NoteService::toDomain)
							.toList();
				});
	}

	public Optional<Note> getNoteByNumber(
			long workspaceId,
			int noteNumber,
			long actorId)
			throws WorkspaceMembershipRequiredException, TransactionException {
		return transactionManager
				.<Optional<Note>, WorkspaceMembershipRequiredException>inTransaction(connection -> {
					authorizationService.requireMember(connection, workspaceId, actorId);

					return noteDao
							.findByWorkspaceIdAndNoteNumber(connection, workspaceId, noteNumber)
							.map(NoteService::toDomain);
				});
	}

	public Note getNote(long noteId, long actorId)
			throws WorkspaceMembershipRequiredException,
			NoteNotFoundException, TransactionException {
		return transactionManager
				.<Note, WorkspaceMembershipRequiredException, NoteNotFoundException>inTransaction2(
						connection -> {
							NoteEntity entity = noteDao.findById(connection, noteId)
									.orElseThrow(() -> new NoteNotFoundException(
											noteId));

							authorizationService.requireMember(
									connection, entity.workspaceId(), actorId);

							return toDomain(entity);
						});
	}

	public Note createNote(NoteCommands.Create command)
			throws WorkspaceMembershipRequiredException,
			WorkspaceAuthorizationException, TransactionException {
		return transactionManager
				.<Note, WorkspaceMembershipRequiredException, WorkspaceAuthorizationException>inTransaction2(
						connection -> {
							authorizationService.requireCanEditWorkspaceContent(
									connection, command.workspaceId(), command.actorId());

							NoteEntity entity = noteDao.create(connection, toData(command));
							return toDomain(entity);
						});
	}

	public Note updateNote(
			long noteId,
			NoteCommands.Update command,
			Instant expectedLastUpdatedAt)
			throws WorkspaceMembershipRequiredException,
			WorkspaceAuthorizationException, NoteNotFoundException, TransactionException, NoteConflictException {
		return transactionManager
				.<Note, NoteNotFoundException, NoteConflictException, WorkspaceMembershipRequiredException, WorkspaceAuthorizationException>inTransaction4(
						connection -> {
							NoteEntity existing = noteDao.findById(connection, noteId)
									.orElseThrow(() -> new NoteNotFoundException(noteId));

							authorizationService.requireCanEditWorkspaceContent(
									connection, existing.workspaceId(), command.actorId());

							NoteEntity updated = noteDao.update(
									connection, noteId, toData(command), expectedLastUpdatedAt)
									.orElse(null);

							if (updated != null) {
								return toDomain(updated);
							}

							// whoops, a concurrent editing note conflict
							Note newest = noteDao.findById(connection, noteId)
									.map(NoteService::toDomain)
									.orElseThrow(() -> new NoteNotFoundException(noteId));

							throw new NoteConflictException(newest);
						});
	}

	public boolean deleteNote(long noteId, long actorId)
			throws WorkspaceMembershipRequiredException,
			WorkspaceAuthorizationException, TransactionException {
		return transactionManager
				.<Boolean, WorkspaceMembershipRequiredException, WorkspaceAuthorizationException>inTransaction2(
						connection -> {
							NoteEntity existing = noteDao.findById(connection, noteId)
									.orElseThrow(() -> new IllegalStateException(
											"Note " + noteId + " not found"));

							authorizationService.requireCanEditWorkspaceContent(
									connection, existing.workspaceId(), actorId);

							return !noteDao.delete(connection, noteId);
						});
	}

	private static Note toDomain(NoteEntity entity) {
		return new Note(
				entity.id(),
				entity.workspaceId(),
				entity.noteNumber(),
				entity.title(),
				entity.body(),
				entity.description(),
				entity.deadline(),
				entity.priority(),
				entity.status(),
				entity.createdById(),
				entity.createdAt(),
				entity.lastUpdatedAt(),
				entity.lastUpdatedById());
	}

	private NoteData.Create toData(NoteCommands.Create command) {
		return new NoteData.Create(
				command.workspaceId(),
				command.title(),
				command.body(),
				command.description(),
				command.deadline(),
				command.priority(),
				command.status(),
				command.actorId());
	}

	private NoteData.Update toData(NoteCommands.Update command) {
		return new NoteData.Update(
				command.title(),
				command.body(),
				command.description(),
				command.deadline(),
				command.priority(),
				command.status(),
				command.actorId());
	}
}
