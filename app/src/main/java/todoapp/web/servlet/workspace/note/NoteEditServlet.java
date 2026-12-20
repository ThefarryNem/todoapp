package todoapp.web.servlet.workspace.note;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.time.zone.ZoneRulesException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import todoapp.AppContext.Services;
import todoapp.domain.note.Note;
import todoapp.domain.note.Priority;
import todoapp.domain.note.Status;
import todoapp.domain.workspace.BadWorkspaceNameException;
import todoapp.domain.workspace.Workspace;
import todoapp.domain.workspace.WorkspaceName;
import todoapp.domain.workspace.member.Role;
import todoapp.persistence.transaction.TransactionException;
import todoapp.service.authorization.WorkspaceAuthorizationException;
import todoapp.service.authorization.WorkspaceMembershipRequiredException;
import todoapp.service.note.NoteCommands;
import todoapp.service.note.NoteConflictException;
import todoapp.service.note.NoteNotFoundException;
import todoapp.web.Bundles;
import todoapp.web.Views;
import todoapp.web.note.NoteEditForm;
import todoapp.web.servlet.Servlets;

@WebServlet(name = "note-edit", urlPatterns = "/WEB-INF/internal/note-edit")
public class NoteEditServlet extends HttpServlet {

	private static final Logger LOG = Logger.getLogger(NoteEditServlet.class.getName());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			NoteEditRoute route = noteEditRoute(req);
			long actorId = Servlets.currentUserId(req);
			var services = (Services) getServletContext().getAttribute("services");
			var workspaceService = services.workspaceService();

			var workspaceOption = workspaceService.findByName(route.ownerId(), route.workspaceName());
			if (workspaceOption.isEmpty()) {
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			Workspace workspace = workspaceOption.orElseThrow();

			var noteOption = services.noteService().getNoteByNumber(
					workspace.id(), route.noteNumber(), actorId);
			if (noteOption.isEmpty()) {
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			Note note = noteOption.orElseThrow();

			// Edit requires editor+.
			var members = workspaceService.listMembers(workspace.id(), actorId);
			Role actorRole = members.stream()
					.filter(m -> m.userId() == actorId)
					.map(m -> m.memberRole())
					.findFirst()
					.orElse(null);
			if (actorRole == null || actorRole == Role.READ_ONLY) {
				resp.sendError(HttpServletResponse.SC_FORBIDDEN);
				return;
			}

			req.setAttribute("form", NoteEditForm.from(note));
			req.setAttribute("workspace", workspace);
			req.setAttribute("noteNumber", note.noteNumber());
			req.setAttribute("priorities", Priority.values());
			req.setAttribute("statuses", Status.values());
			req.getRequestDispatcher(Views.NOTE_EDIT).forward(req, resp);

		} catch (BadWorkspaceNameException e) {
			LOG.log(Level.SEVERE, "Invalid workspace name in request: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (MalformedNoteEditRouteException e) {
			LOG.log(Level.SEVERE, "Malformed note-edit route", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (WorkspaceMembershipRequiredException e) {
			LOG.log(Level.WARNING, "Note edit denied (not a member): actorId={0}, workspaceId={1}",
					new Object[] { e.actorId(), e.workspaceId() });
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
		} catch (TransactionException e) {
			LOG.log(Level.SEVERE, "Loading note edit failed: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			NoteEditRoute route = noteEditRoute(req);
			long actorId = Servlets.currentUserId(req);
			var services = (Services) getServletContext().getAttribute("services");
			var workspaceService = services.workspaceService();

			var workspaceOption = workspaceService.findByName(route.ownerId(), route.workspaceName());
			if (workspaceOption.isEmpty()) {
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			Workspace workspace = workspaceOption.orElseThrow();

			var noteOption = services.noteService().getNoteByNumber(
					workspace.id(), route.noteNumber(), actorId);
			if (noteOption.isEmpty()) {
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			Note note = noteOption.orElseThrow();

			// Read and validate form fields.
			var title = trimOrEmpty(req.getParameter("title"));
			var body = trimOrEmpty(req.getParameter("body"));
			var description = emptyToNull(req.getParameter("description"));
			var deadlineRaw = emptyToNull(req.getParameter("deadline"));
			var priorityRaw = emptyToNull(req.getParameter("priority"));
			var statusRaw = emptyToNull(req.getParameter("status"));
			var expectedRaw = emptyToNull(req.getParameter("expectedLastUpdatedAt"));

			var errors = new ArrayList<String>();

			if (title.isEmpty()) {
				errors.add(Bundles.messages(req, "note.error.titleRequired"));
			}

			var timeZoneRaw = emptyToNull(req.getParameter("timeZone"));
			Instant deadline = null;
			if (deadlineRaw != null) {
				try {
					var local = LocalDateTime.parse(deadlineRaw);
					if (timeZoneRaw == null) {
						deadline = local.toInstant(ZoneOffset.UTC);
					} else {
						var zone = ZoneId.of(timeZoneRaw);
						deadline = local.atZone(zone).toInstant();
					}
				} catch (DateTimeException e) {
					errors.add(Bundles.messages(req, "note.error.deadlineInvalid"));
				}
			}

			Priority priority = Priority.LOW;
			if (priorityRaw != null) {
				try {
					priority = Priority.valueOf(priorityRaw);
				} catch (IllegalArgumentException e) {
					errors.add(Bundles.messages(req, "note.error.priorityInvalid"));
				}
			}

			Status status = Status.NOT_STARTED;
			if (statusRaw != null) {
				try {
					status = Status.valueOf(statusRaw);
				} catch (IllegalArgumentException e) {
					errors.add(Bundles.messages(req, "note.error.statusInvalid"));
				}
			}

			Instant expected = null;
			if (expectedRaw != null) {
				try {
					expected = Instant.parse(expectedRaw);
				} catch (DateTimeParseException e) {
					errors.add(Bundles.messages(req, "note.error.expectedInvalid"));
				}
			} else {
				errors.add(Bundles.messages(req, "note.error.expectedInvalid"));
			}

			NoteEditForm submittedForm = new NoteEditForm(
					title, body,
					description == null ? "" : description,
					deadlineRaw == null ? "" : deadlineRaw,
					"", // ← deadlineIso: don't let JS overwrite the submitted value
					priorityRaw == null ? "" : priorityRaw,
					statusRaw == null ? "" : statusRaw,
					expectedRaw == null ? "" : expectedRaw);

			if (!errors.isEmpty()) {
				LOG.log(Level.INFO, "Note edit rejected: {0} validation errors", errors.size());
				renderEditForm(req, resp, workspace, note.noteNumber(), submittedForm, null, errors);
				return;
			}

			var command = new NoteCommands.Update(
					title,
					body,
					description,
					deadline,
					priority,
					status,
					actorId);

			try {
				services.noteService().updateNote(note.id(), command, expected);

				LOG.log(Level.INFO, "Note updated: noteId={0}, actorId={1}",
						new Object[] { note.id(), actorId });
				resp.sendRedirect(req.getContextPath()
						+ "/workspaces/" + route.ownerId() + "/"
						+ route.workspaceName().value()
						+ "/notes/" + note.noteNumber());
				return;

			} catch (NoteConflictException e) {
				Note currentNote = e.newestNote();
				LOG.log(Level.INFO, "Note edit conflict: noteId={0}, actorId={1}",
						new Object[] { note.id(), actorId });

				// Update expectedLastUpdatedAt to the current state so that a
				// resubmit succeeds; the user may still edit the form contents.
				NoteEditForm conflictForm = new NoteEditForm(
						title, body,
						description == null ? "" : description,
						deadlineRaw == null ? "" : deadlineRaw,
						"",
						priorityRaw == null ? "" : priorityRaw,
						statusRaw == null ? "" : statusRaw,
						currentNote.lastUpdatedAt().toString());

				var conflictErrors = List.of(
						Bundles.messages(req, "note.edit.conflict.message"));
				renderEditForm(req, resp, workspace, note.noteNumber(),
						conflictForm, currentNote, conflictErrors);
				return;
			}

		} catch (BadWorkspaceNameException e) {
			LOG.log(Level.SEVERE, "Invalid workspace name in request: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (MalformedNoteEditRouteException e) {
			LOG.log(Level.SEVERE, "Malformed note-edit route", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (WorkspaceMembershipRequiredException e) {
			LOG.log(Level.WARNING, "Note edit denied (not a member): actorId={0}, workspaceId={1}",
					new Object[] { e.actorId(), e.workspaceId() });
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
		} catch (WorkspaceAuthorizationException e) {
			LOG.log(Level.WARNING,
					"Note edit denied (insufficient role): actorId={0}, workspaceId={1}, minimumRole={2}",
					new Object[] { e.actorId(), e.workspaceId(), e.minimumRole() });
			// Re-render edit form with error message.
			try {
				NoteEditRoute route = noteEditRoute(req);
				var services = (Services) getServletContext().getAttribute("services");
				var workspaceOption = services.workspaceService()
						.findByName(route.ownerId(), route.workspaceName());
				if (workspaceOption.isEmpty()) {
					resp.sendError(HttpServletResponse.SC_NOT_FOUND);
					return;
				}
				Workspace workspace = workspaceOption.orElseThrow();
				NoteEditForm form = new NoteEditForm(
						trimOrEmpty(req.getParameter("title")),
						trimOrEmpty(req.getParameter("body")),
						emptyToNullOrEmpty(req.getParameter("description")),
						emptyToNullOrEmpty(req.getParameter("deadline")),
						"",
						emptyToNullOrEmpty(req.getParameter("priority")),
						emptyToNullOrEmpty(req.getParameter("status")),
						emptyToNullOrEmpty(req.getParameter("expectedLastUpdatedAt")));
				renderEditForm(req, resp, workspace, route.noteNumber(), form, null,
						List.of(Bundles.messages(req, "note.error.notPrivileged")));
			} catch (Exception inner) {
				resp.sendError(HttpServletResponse.SC_FORBIDDEN);
			}
		} catch (NoteNotFoundException e) {
			LOG.log(Level.WARNING, "Note not found for edit: noteId={0}", e.noteId());
			resp.sendError(HttpServletResponse.SC_NOT_FOUND);
		} catch (TransactionException e) {
			LOG.log(Level.SEVERE, "Note edit failed: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}

	private void renderEditForm(HttpServletRequest req, HttpServletResponse resp,
			Workspace workspace, int noteNumber,
			NoteEditForm form, Note currentNote,
			List<String> errors)
			throws ServletException, IOException {
		req.setAttribute("form", form);
		req.setAttribute("workspace", workspace);
		req.setAttribute("noteNumber", noteNumber);
		req.setAttribute("priorities", Priority.values());
		req.setAttribute("statuses", Status.values());
		req.setAttribute("errors", errors);
		if (currentNote != null) {
			req.setAttribute("currentNote", currentNote);
			if (currentNote.deadline() != null) {
				req.setAttribute("currentNoteDeadlineIso", currentNote.deadline().toString());
			}
		}
		req.getRequestDispatcher(Views.NOTE_EDIT).forward(req, resp);
	}

	private record NoteEditRoute(long ownerId, WorkspaceName workspaceName, int noteNumber) {
	}

	private static NoteEditRoute noteEditRoute(HttpServletRequest req)
			throws BadWorkspaceNameException, MalformedNoteEditRouteException {
		String pathInfo = req.getPathInfo();
		if (pathInfo == null || !pathInfo.startsWith("/")) {
			throw new MalformedNoteEditRouteException("Missing or invalid path");
		}
		String[] parts = pathInfo.substring(1).split("/", -1);
		if (parts.length != 5
				|| parts[0].isBlank() || parts[1].isBlank()
				|| !"notes".equals(parts[2]) || parts[3].isBlank()
				|| !"edit".equals(parts[4])) {
			throw new MalformedNoteEditRouteException(
					"Expected /{ownerId}/{workspaceName}/notes/{noteNumber}/edit");
		}
		long ownerId;
		try {
			ownerId = Long.parseLong(parts[0]);
		} catch (NumberFormatException e) {
			throw new MalformedNoteEditRouteException("Invalid owner user ID", e);
		}
		if (ownerId <= 0)
			throw new MalformedNoteEditRouteException("Owner user ID must be positive");
		int noteNumber;
		try {
			noteNumber = Integer.parseInt(parts[3]);
		} catch (NumberFormatException e) {
			throw new MalformedNoteEditRouteException("Invalid note number", e);
		}
		if (noteNumber <= 0)
			throw new MalformedNoteEditRouteException("Note number must be positive");
		return new NoteEditRoute(ownerId, new WorkspaceName(parts[1]), noteNumber);
	}

	private static String trimOrEmpty(String s) {
		return s == null ? "" : s.trim();
	}

	private static String emptyToNull(String s) {
		if (s == null)
			return null;
		String t = s.trim();
		return t.isEmpty() ? null : t;
	}

	private static String emptyToNullOrEmpty(String s) {
		return s == null ? "" : s.trim();
	}
}

class MalformedNoteEditRouteException extends Exception {
	public MalformedNoteEditRouteException(String message) {
		super(message);
	}

	public MalformedNoteEditRouteException(String message, Throwable cause) {
		super(message, cause);
	}
}
