package todoapp.service.tag;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import todoapp.domain.tag.BadTagNameException;
import todoapp.domain.tag.Tag;
import todoapp.domain.tag.TagName;
import todoapp.persistence.note.NoteDao;
import todoapp.persistence.note.NoteEntity;
import todoapp.persistence.note.NoteTagsDao;
import todoapp.persistence.tag.TagDao;
import todoapp.persistence.tag.TagData;
import todoapp.persistence.tag.TagEntity;
import todoapp.persistence.transaction.TransactionException;
import todoapp.persistence.transaction.TransactionManager;
import todoapp.service.authorization.WorkspaceAuthorizationException;
import todoapp.service.authorization.WorkspaceAuthorizationService;
import todoapp.service.authorization.WorkspaceMembershipRequiredException;
import todoapp.service.note.NoteNotFoundException;
import todoapp.service.tag.TagCommands.AddToNote;
import todoapp.service.tag.TagCommands.Create;
import todoapp.service.tag.TagCommands.Delete;
import todoapp.service.tag.TagCommands.RemoveFromNote;
import todoapp.service.tag.TagCommands.SetNoteTags;
import todoapp.service.workspace.WorkspaceMemberTransactionExecutor;

public final class TagService {
	private static final Logger LOGGER = Logger.getLogger(TagService.class.getName());

	private final TransactionManager transactionManager;
	private final TagDao tagDao;
	private final NoteTagsDao noteTagsDao;
	private final NoteDao noteDao;
	private final WorkspaceAuthorizationService authorizationService;

	public TagService(
			TransactionManager transactionManager,
			TagDao tagDao,
			NoteTagsDao noteTagsDao,
			NoteDao noteDao,
			WorkspaceAuthorizationService authorizationService) {
		this.transactionManager = transactionManager;
		this.tagDao = tagDao;
		this.noteTagsDao = noteTagsDao;
		this.noteDao = noteDao;
		this.authorizationService = authorizationService;
	}

	public Tag createTag(long userId, Create command)
			throws BadTagNameException,
			WorkspaceAuthorizationException,
			WorkspaceMembershipRequiredException, RuntimeException, TransactionException {
		var tagName = new TagName(command.tagName());

		TagEntity entity = WorkspaceMemberTransactionExecutor.inAuthorizedWorkspaceTransaction(
				transactionManager,
				connection -> {
					authorizationService.requireCanEditWorkspaceContent(
							connection, command.workspaceId(), userId);

					return tagDao.create(
							connection,
							command.workspaceId(),
							new TagData.Create(tagName));
				});

		return toDomain(entity);
	}

	public boolean deleteTag(long userId, Delete command)
			throws WorkspaceAuthorizationException,
			WorkspaceMembershipRequiredException, RuntimeException, TransactionException {
		return WorkspaceMemberTransactionExecutor.inAuthorizedWorkspaceTransaction(
				transactionManager,
				connection -> {
					authorizationService.requireCanEditWorkspaceContent(
							connection, command.workspaceId(), userId);

					return tagDao.delete(
							connection, command.workspaceId(), command.tagId());
				});
	}

	public boolean addTagToNote(long userId, AddToNote command)
			throws WorkspaceAuthorizationException,
			WorkspaceMembershipRequiredException, RuntimeException, TransactionException {
		return WorkspaceMemberTransactionExecutor.inAuthorizedWorkspaceTransaction(
				transactionManager,
				connection -> {
					authorizationService.requireCanEditWorkspaceContent(
							connection, command.workspaceId(), userId);

					return noteTagsDao.add(
							connection,
							command.workspaceId(),
							command.noteId(),
							command.tagId());
				});
	}

	public boolean removeTagFromNote(long userId, RemoveFromNote command)
			throws WorkspaceAuthorizationException,
			WorkspaceMembershipRequiredException, RuntimeException, TransactionException {
		return WorkspaceMemberTransactionExecutor.inAuthorizedWorkspaceTransaction(
				transactionManager,
				connection -> {
					authorizationService.requireCanEditWorkspaceContent(
							connection, command.workspaceId(), userId);

					return noteTagsDao.remove(
							connection,
							command.noteId(),
							command.tagId());
				});
	}

	public void setNoteTags(long userId, SetNoteTags command)
			throws WorkspaceAuthorizationException,
			WorkspaceMembershipRequiredException, TransactionException {
		var tagIds = List.copyOf(command.tagIds());

		transactionManager
				.<WorkspaceAuthorizationException, WorkspaceMembershipRequiredException>runInTransaction2(
						connection -> {
							authorizationService.requireCanEditWorkspaceContent(
									connection, command.workspaceId(), userId);

							noteTagsDao.replaceForNote(
									connection,
									command.workspaceId(),
									command.noteId(),
									tagIds);
						});
	}

	public List<Tag> listTagsInWorkspace(long workspaceId, long userId)
			throws WorkspaceMembershipRequiredException, WorkspaceAuthorizationException, RuntimeException,
			TransactionException {
		var entities = WorkspaceMemberTransactionExecutor.inAuthorizedWorkspaceTransaction(
				transactionManager,
				connection -> {
					authorizationService.requireMember(
							connection, workspaceId, userId);

					return tagDao.findByWorkspaceId(connection, workspaceId);
				});

		return toDomain(entities);
	}

	// yum
	public List<Tag> getTagsForNote(long noteId, long actorId)
			throws NoteNotFoundException,
			WorkspaceMembershipRequiredException, RuntimeException, TransactionException {
		var entities = transactionManager
				.<List<TagEntity>, NoteNotFoundException, WorkspaceMembershipRequiredException>inTransaction2(
						connection -> {
							NoteEntity note = noteDao.findById(connection, noteId)
									.orElseThrow(() -> new NoteNotFoundException(noteId));

							authorizationService.requireMember(
									connection, note.workspaceId(), actorId);

							return tagDao.findByNoteId(connection, noteId);
						});

		return toDomain(entities);
	}

	private static List<Tag> toDomain(List<TagEntity> entities) {
		var tags = new ArrayList<Tag>(entities.size());

		for (var entity : entities) {
			try {
				tags.add(toDomain(entity));
			} catch (CorruptedTagDataException e) {
				LOGGER.log(
						Level.WARNING,
						"Skipping tag with invalid name: tagId={0}, violations={1}",
						new Object[] {
								e.tagId(),
								e.violations()
						});
			}
		}

		return tags;
	}

	private static Tag toDomain(TagEntity entity) {
		try {
			return new Tag(
					entity.id(),
					entity.workspaceId(),
					new TagName(entity.tagName()));
		} catch (BadTagNameException e) {
			throw new CorruptedTagDataException(
					entity.id(), e.violations(), e);
		}
	}
}
