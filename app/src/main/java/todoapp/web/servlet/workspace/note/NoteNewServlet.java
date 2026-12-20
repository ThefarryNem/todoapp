package todoapp.web.servlet.workspace.note;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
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
import todoapp.domain.note.Priority;
import todoapp.domain.note.Status;
import todoapp.domain.workspace.BadWorkspaceNameException;
import todoapp.domain.workspace.WorkspaceName;
import todoapp.persistence.transaction.TransactionException;
import todoapp.service.authorization.WorkspaceAuthorizationException;
import todoapp.service.authorization.WorkspaceMembershipRequiredException;
import todoapp.service.note.NoteCommands;
import todoapp.web.Bundles;
import todoapp.web.Views;
import todoapp.web.servlet.Servlets;

@WebServlet(name = "note-new", urlPatterns = "/WEB-INF/internal/note-new")
public class NoteNewServlet extends HttpServlet {
	private static final Logger LOG = Logger.getLogger(NoteNewServlet.class.getName());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			NoteNewRoute route = noteNewRoute(req);
			setRouteAttributes(req, route);

			var services = (Services) getServletContext().getAttribute("services");
			var workspaceOption = services.workspaceService()
					.findByName(route.ownerId(), route.workspaceName());
			if (workspaceOption.isEmpty()) {
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			req.setAttribute("workspace", workspaceOption.orElseThrow());

			renderForm(req, resp, List.of());
		} catch (BadWorkspaceNameException e) {
			LOG.log(Level.WARNING, "Invalid workspace name in request: {0}", req.getRequestURI());
			resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
		} catch (MalformedNoteNewRouteException e) {
			LOG.log(Level.SEVERE, "Malformed note-new route", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (TransactionException e) {
			LOG.log(Level.SEVERE, "Failed to lookup workspace's name: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			NoteNewRoute route = noteNewRoute(req);
			setRouteAttributes(req, route);

			var title = trimOrEmpty(req.getParameter("title"));
			var body = trimOrEmpty(req.getParameter("body"));
			var description = emptyToNull(req.getParameter("description"));
			var deadlineRaw = emptyToNull(req.getParameter("deadline"));
			var priorityRaw = emptyToNull(req.getParameter("priority"));
			var statusRaw = emptyToNull(req.getParameter("status"));

			// 3. Validate.
			List<String> errors = new ArrayList<>();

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

			if (!errors.isEmpty()) {
				LOG.log(Level.INFO, "Note creation rejected: {0} errors", errors.size());
				renderForm(req, resp, errors);
				return;
			}

			// 4. Resolve workspace and create the note.
			long actorId = Servlets.currentUserId(req);
			var services = (Services) getServletContext().getAttribute("services");
			var workspaceService = services.workspaceService();

			var workspaceOption = workspaceService.findByName(route.ownerId(), route.workspaceName());
			if (workspaceOption.isEmpty()) {
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			var workspace = workspaceOption.orElseThrow();

			var command = new NoteCommands.Create(
					workspace.id(), title, body, description, deadline, priority, status, actorId);
			var note = services.noteService().createNote(command);

			LOG.log(Level.INFO, "Note created: workspaceId={0}, actorId={1}, noteId={2}",
					new Object[] { workspace.id(), actorId, note.id() });

			resp.sendRedirect(req.getContextPath()
					+ "/workspaces/" + route.ownerId() + "/"
					+ route.workspaceName().value() + "/notes");

		} catch (BadWorkspaceNameException e) {
			LOG.log(Level.WARNING, "Invalid workspace name in request: {0}", req.getRequestURI());
			resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
		} catch (MalformedNoteNewRouteException e) {
			LOG.log(Level.SEVERE, "Malformed note-new route", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (WorkspaceMembershipRequiredException e) {
			LOG.log(Level.WARNING,
					"Note creation denied (not a member): actorId={0}, workspaceId={1}",
					new Object[] { e.actorId(), e.workspaceId() });
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
		} catch (WorkspaceAuthorizationException e) {
			LOG.log(Level.WARNING,
					"Note creation denied (insufficient role): actorId={0}, workspaceId={1}, minimumRole={2}",
					new Object[] { e.actorId(), e.workspaceId(), e.minimumRole() });
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
		} catch (TransactionException e) {
			LOG.log(Level.SEVERE, "Note creation failed: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}

	private static void setRouteAttributes(HttpServletRequest req, NoteNewRoute route) {
		req.setAttribute("ownerId", route.ownerId());
		req.setAttribute("workspaceName", route.workspaceName().value());
	}

	private record NoteNewRoute(long ownerId, WorkspaceName workspaceName) {
	}

	private static NoteNewRoute noteNewRoute(HttpServletRequest req)
			throws BadWorkspaceNameException, MalformedNoteNewRouteException {
		String pathInfo = req.getPathInfo();
		if (pathInfo == null || !pathInfo.startsWith("/")) {
			throw new MalformedNoteNewRouteException("Missing or invalid path");
		}
		String[] parts = pathInfo.substring(1).split("/", -1);
		if (parts.length != 4
				|| parts[0].isBlank() || parts[1].isBlank()
				|| !"notes".equals(parts[2])
				|| !"new".equals(parts[3])) {
			throw new MalformedNoteNewRouteException("Expected /{ownerId}/{workspaceName}/notes/new");
		}
		long ownerId;
		try {
			ownerId = Long.parseLong(parts[0]);
		} catch (NumberFormatException e) {
			throw new MalformedNoteNewRouteException("Invalid owner user ID", e);
		}
		if (ownerId <= 0) {
			throw new MalformedNoteNewRouteException("Owner user ID must be positive");
		}
		return new NoteNewRoute(ownerId, new WorkspaceName(parts[1]));
	}

	private void renderForm(HttpServletRequest req, HttpServletResponse resp, List<String> errors)
			throws ServletException, IOException {
		req.setAttribute("errors", errors);
		req.setAttribute("priorities", Priority.values());
		req.setAttribute("statuses", Status.values());
		req.getRequestDispatcher(Views.NOTE_NEW).forward(req, resp);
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
}

class MalformedNoteNewRouteException extends Exception {
	public MalformedNoteNewRouteException(String message) {
		super(message);
	}

	public MalformedNoteNewRouteException(String message, Throwable cause) {
		super(message, cause);
	}
}
