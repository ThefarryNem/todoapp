package todoapp.web.servlet.workspace.note;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import todoapp.AppContext.Services;
import todoapp.domain.note.Note;
import todoapp.domain.workspace.BadWorkspaceNameException;
import todoapp.domain.workspace.Workspace;
import todoapp.domain.workspace.WorkspaceName;
import todoapp.persistence.transaction.TransactionException;
import todoapp.service.authorization.WorkspaceAuthorizationException;
import todoapp.service.authorization.WorkspaceMembershipRequiredException;
import todoapp.service.note.NoteNotFoundException;
import todoapp.web.servlet.Servlets;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet(name = "note-delete", urlPatterns = "/WEB-INF/internal/note-delete")
public class NoteDeleteServlet extends HttpServlet {

	private static final Logger LOG = Logger.getLogger(NoteDeleteServlet.class.getName());

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			NoteDeleteRoute route = noteDeleteRoute(req);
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

			services.noteService().deleteNote(note.id(), actorId);

			LOG.log(Level.INFO, "Note deleted: noteId={0}, actorId={1}",
					new Object[] { note.id(), actorId });
			resp.sendRedirect(req.getContextPath()
					+ "/workspaces/" + route.ownerId() + "/"
					+ route.workspaceName().value() + "/notes");

		} catch (BadWorkspaceNameException e) {
			LOG.log(Level.SEVERE, "Invalid workspace name in request: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (MalformedNoteDeleteRouteException e) {
			LOG.log(Level.SEVERE, "Malformed note-delete route", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (WorkspaceMembershipRequiredException e) {
			LOG.log(Level.WARNING, "Note delete denied (not a member): actorId={0}, workspaceId={1}",
					new Object[] { e.actorId(), e.workspaceId() });
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
		} catch (WorkspaceAuthorizationException e) {
			LOG.log(Level.WARNING,
					"Note delete denied (insufficient role): actorId={0}, workspaceId={1}, minimumRole={2}",
					new Object[] { e.actorId(), e.workspaceId(), e.minimumRole() });
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
		} catch (TransactionException e) {
			LOG.log(Level.SEVERE, "Note delete failed: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}

	private record NoteDeleteRoute(long ownerId, WorkspaceName workspaceName, int noteNumber) {
	}

	private static NoteDeleteRoute noteDeleteRoute(HttpServletRequest req)
			throws BadWorkspaceNameException, MalformedNoteDeleteRouteException {
		String pathInfo = req.getPathInfo();
		if (pathInfo == null || !pathInfo.startsWith("/")) {
			throw new MalformedNoteDeleteRouteException("Missing or invalid path");
		}
		String[] parts = pathInfo.substring(1).split("/", -1);
		if (parts.length != 5
				|| parts[0].isBlank() || parts[1].isBlank()
				|| !"notes".equals(parts[2]) || parts[3].isBlank()
				|| !"delete".equals(parts[4])) {
			throw new MalformedNoteDeleteRouteException(
					"Expected /{ownerId}/{workspaceName}/notes/{noteNumber}/delete");
		}
		long ownerId;
		try {
			ownerId = Long.parseLong(parts[0]);
		} catch (NumberFormatException e) {
			throw new MalformedNoteDeleteRouteException("Invalid owner user ID", e);
		}
		if (ownerId <= 0)
			throw new MalformedNoteDeleteRouteException("Owner user ID must be positive");
		int noteNumber;
		try {
			noteNumber = Integer.parseInt(parts[3]);
		} catch (NumberFormatException e) {
			throw new MalformedNoteDeleteRouteException("Invalid note number", e);
		}
		if (noteNumber <= 0)
			throw new MalformedNoteDeleteRouteException("Note number must be positive");
		return new NoteDeleteRoute(ownerId, new WorkspaceName(parts[1]), noteNumber);
	}
}

class MalformedNoteDeleteRouteException extends Exception {
	public MalformedNoteDeleteRouteException(String message) {
		super(message);
	}

	public MalformedNoteDeleteRouteException(String message, Throwable cause) {
		super(message, cause);
	}
}
