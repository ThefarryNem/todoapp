package todoapp.web.servlet.workspace;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import todoapp.AppContext.Services;
import todoapp.domain.workspace.member.WorkspaceMember;
import todoapp.domain.note.Note;
import todoapp.domain.user.User;
import todoapp.domain.workspace.BadWorkspaceNameException;
import todoapp.domain.workspace.Workspace;
import todoapp.domain.workspace.WorkspaceName;
import todoapp.domain.workspace.member.Role;
import todoapp.persistence.transaction.TransactionException;
import todoapp.service.authorization.WorkspaceMembershipRequiredException;
import todoapp.web.Views;
import todoapp.web.note.NoteSortDirectionMapper;
import todoapp.web.note.NoteSortFieldMapper;
import todoapp.web.servlet.Servlets;

@WebServlet(name = "workspace-detail", urlPatterns = "/WEB-INF/internal/workspace-detail")
public class WorkspaceDetailServlet extends HttpServlet {

	private static final Logger LOGGER = Logger.getLogger(WorkspaceDetailServlet.class.getName());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			var services = (Services) getServletContext().getAttribute("services");
			var workspaceService = services.workspaceService();
			var noteService = services.noteService();
			var userService = services.userService();

			WorkspaceRoute route = workspaceRoute(req);
			long actorId = Servlets.currentUserId(req);

			var workspaceOption = workspaceService.findByName(route.ownerId(), route.workspaceName());
			if (workspaceOption.isEmpty()) {
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			Workspace workspace = workspaceOption.orElseThrow();

			Role actorRole = workspaceService.getUserRole(workspace.id(), actorId)
					.orElseThrow(() -> new WorkspaceMembershipRequiredException(workspace.id(), actorId));
			boolean canEdit = actorRole == Role.EDITOR
					|| actorRole == Role.ADMIN
					|| actorRole == Role.OWNER;

			String ownerEmail = userService.findById(workspace.ownerId())
					.map(User::email)
					.orElse("user #" + workspace.ownerId());

			var sortBy = NoteSortFieldMapper.parseOrDefault(req.getParameter("sort"));
			var sortDir = NoteSortDirectionMapper.parseOrDefault(req.getParameter("dir"));
			List<Note> notes = noteService.listNotes(workspace.id(), actorId, sortBy, sortDir);

			req.setAttribute("workspace", workspace);
			req.setAttribute("ownerEmail", ownerEmail);
			req.setAttribute("notes", notes);
			req.setAttribute("sortField", sortBy.name());
			req.setAttribute("sortDir", sortDir.name());
			req.setAttribute("canEdit", canEdit);

			req.getRequestDispatcher(Views.WORKSPACE_DETAIL).forward(req, resp);

		} catch (BadWorkspaceNameException e) {
			LOGGER.log(Level.WARNING, "Invalid workspace name in request: {0}", req.getRequestURI());
			resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
		} catch (IllegalArgumentException e) {
			LOGGER.log(Level.WARNING, "Invalid workspace detail request: {0}", req.getRequestURI());
			resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
		} catch (MalformedWorkspaceRouteException e) {
			LOGGER.log(Level.SEVERE, "Malformed WorkspaceRoute", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (WorkspaceMembershipRequiredException e) {
			LOGGER.log(Level.WARNING,
					"Workspace membership required: userId={0}, workspaceId={1}",
					new Object[] { e.actorId(), e.workspaceId() });
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
		} catch (TransactionException e) {
			LOGGER.log(Level.SEVERE, "Loading workspace detail failed: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}

	private record WorkspaceRoute(long ownerId, WorkspaceName workspaceName) {
	}

	private static WorkspaceRoute workspaceRoute(HttpServletRequest req)
			throws BadWorkspaceNameException, MalformedWorkspaceRouteException {
		String pathInfo = req.getPathInfo();
		if (pathInfo == null || !pathInfo.startsWith("/")) {
			throw new MalformedWorkspaceRouteException("Missing or invalid workspace path");
		}
		String[] parts = pathInfo.substring(1).split("/", -1);
		if (parts.length != 3
				|| parts[0].isBlank() || parts[1].isBlank()
				|| !"notes".equals(parts[2])) {
			throw new MalformedWorkspaceRouteException("Expected /{ownerId}/{workspaceName}/notes");
		}
		long ownerId;
		try {
			ownerId = Long.parseLong(parts[0]);
		} catch (NumberFormatException e) {
			throw new MalformedWorkspaceRouteException("Invalid owner user ID in workspace path", e);
		}
		if (ownerId <= 0) {
			throw new MalformedWorkspaceRouteException("Owner user ID must be positive");
		}
		return new WorkspaceRoute(ownerId, new WorkspaceName(parts[1]));
	}
}

class MalformedWorkspaceRouteException extends Exception {
	public MalformedWorkspaceRouteException(String message) {
		super(message);
	}

	public MalformedWorkspaceRouteException(String message, Throwable cause) {
		super(message, cause);
	}
}
