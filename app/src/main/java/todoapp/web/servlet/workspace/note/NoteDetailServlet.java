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
import todoapp.domain.workspace.member.Role;
import todoapp.domain.user.User;
import todoapp.persistence.transaction.TransactionException;
import todoapp.service.authorization.WorkspaceMembershipRequiredException;
import todoapp.web.Views;
import todoapp.web.servlet.Servlets;

import java.io.IOException;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet(name = "note-detail", urlPatterns = "/WEB-INF/internal/note-detail")
public class NoteDetailServlet extends HttpServlet {
	private static final Logger LOGGER = Logger.getLogger(NoteDetailServlet.class.getName());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			NoteDetailRoute route = noteDetailRoute(req);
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

			var userService = services.userService();
			String authorLabel = userService.findById(note.createdById())
					.map(User::email)
					.orElse("user #" + note.createdById());
			String lastEditorLabel = userService.findById(note.lastUpdatedById())
					.map(User::email)
					.orElse("user #" + note.lastUpdatedById());

			// Determine whether actor can edit (editor/admin/owner).
			var members = workspaceService.listMembers(workspace.id(), actorId);
			Role actorRole = members.stream()
					.filter(m -> m.userId() == actorId)
					.map(m -> m.memberRole())
					.findFirst()
					.orElse(null);
			boolean canEdit = actorRole == Role.EDITOR
					|| actorRole == Role.ADMIN
					|| actorRole == Role.OWNER;

			req.setAttribute("workspace", workspace);
			req.setAttribute("note", note);
			req.setAttribute("authorLabel", authorLabel);
			req.setAttribute("lastEditorLabel", lastEditorLabel);
			req.setAttribute("createdAtIso", note.createdAt().toString());
			req.setAttribute("lastUpdatedAtIso", note.lastUpdatedAt().toString());
			if (note.deadline() != null) {
				req.setAttribute("deadlineIso", note.deadline().toString());
			}
			req.setAttribute("canEdit", canEdit);

			req.getRequestDispatcher(Views.NOTE_DETAIL).forward(req, resp);

		} catch (BadWorkspaceNameException e) {
			LOGGER.log(Level.SEVERE, "Invalid workspace name in request: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (MalformedNoteDetailRouteException e) {
			LOGGER.log(Level.SEVERE, "Malformed note-detail route", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (WorkspaceMembershipRequiredException e) {
			LOGGER.log(Level.WARNING, "Note detail denied (not a member): actorId={0}, workspaceId={1}",
					new Object[] { e.actorId(), e.workspaceId() });
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
		} catch (TransactionException e) {
			LOGGER.log(Level.SEVERE, "Loading note detail failed: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}

	private record NoteDetailRoute(long ownerId, WorkspaceName workspaceName, int noteNumber) {
	}

	private static NoteDetailRoute noteDetailRoute(HttpServletRequest req)
			throws BadWorkspaceNameException, MalformedNoteDetailRouteException {
		String pathInfo = req.getPathInfo();
		if (pathInfo == null || !pathInfo.startsWith("/")) {
			throw new MalformedNoteDetailRouteException("Missing or invalid path");
		}
		String[] parts = pathInfo.substring(1).split("/", -1);
		if (parts.length != 4
				|| parts[0].isBlank() || parts[1].isBlank()
				|| !"notes".equals(parts[2]) || parts[3].isBlank()) {
			throw new MalformedNoteDetailRouteException("Expected /{ownerId}/{workspaceName}/notes/{noteNumber}");
		}
		long ownerId;
		try {
			ownerId = Long.parseLong(parts[0]);
		} catch (NumberFormatException e) {
			throw new MalformedNoteDetailRouteException("Invalid owner user ID", e);
		}
		if (ownerId <= 0)
			throw new MalformedNoteDetailRouteException("Owner user ID must be positive");
		int noteNumber;
		try {
			noteNumber = Integer.parseInt(parts[3]);
		} catch (NumberFormatException e) {
			throw new MalformedNoteDetailRouteException("Invalid note number", e);
		}
		if (noteNumber <= 0)
			throw new MalformedNoteDetailRouteException("Note number must be positive");
		return new NoteDetailRoute(ownerId, new WorkspaceName(parts[1]), noteNumber);
	}
}

class MalformedNoteDetailRouteException extends Exception {
	public MalformedNoteDetailRouteException(String message) {
		super(message);
	}

	public MalformedNoteDetailRouteException(String message, Throwable cause) {
		super(message, cause);
	}
}
