package todoapp.web.servlet.workspace;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import todoapp.AppContext.Services;
import todoapp.domain.workspace.BadWorkspaceNameException;
import todoapp.domain.workspace.Workspace;
import todoapp.domain.workspace.WorkspaceName;
import todoapp.domain.workspace.member.Role;
import todoapp.persistence.transaction.TransactionException;
import todoapp.service.authorization.CannotAssignOwnerRoleException;
import todoapp.service.authorization.CannotChangeOwnRoleException;
import todoapp.service.authorization.WorkspaceAuthorizationException;
import todoapp.service.authorization.WorkspaceMembershipRequiredException;
import todoapp.service.workspace.WorkspaceCommands;
import todoapp.web.Bundles;
import todoapp.web.Views;
import todoapp.web.note.NoteSortDirectionMapper;
import todoapp.web.note.NoteSortFieldMapper;
import todoapp.web.servlet.Servlets;

@WebServlet(name = "workspace-detail", urlPatterns = "/WEB-INF/internal/workspace-detail")
public class WorkspaceDetailServlet extends HttpServlet {

	private static final Logger LOGGER = Logger.getLogger(WorkspaceDetailServlet.class.getName());

	// Whitelist of error codes the ?error= query param may carry.
	// Maps code → bundle key; anything not in the map is ignored (so a user
	// can't inject arbitrary keys via the URL).
	private static final Map<String, String> ERROR_CODES = Map.of(
			"cannotChangeOwnRole", "workspace.error.cannotChangeOwnRole",
			"notPrivilegedEnough", "workspace.error.notPrivilegedEnough");

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			var services = (Services) getServletContext().getAttribute("services");
			var workspaceService = services.workspaceService();
			var noteService = services.noteService();

			WorkspaceRoute route = workspaceRoute(req);
			long actorId = Servlets.currentUserId(req);

			var workspaceOption = workspaceService.findByName(route.ownerId(), route.workspaceName());
			if (workspaceOption.isEmpty()) {
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			Workspace workspace = workspaceOption.orElseThrow();

			var members = workspaceService.listMembers(workspace.id(), actorId);

			var sortBy = NoteSortFieldMapper.parseOrDefault(req.getParameter("sort"));
			var sortDir = NoteSortDirectionMapper.parseOrDefault(req.getParameter("dir"));

			var notes = noteService.listNotes(workspace.id(), actorId, sortBy, sortDir);

			Map<Long, List<Role>> assignableByTarget = workspaceService.getAssignableRolesForAllMembers(workspace.id(),
					actorId);

			List<MemberView> memberViews = members.stream()
					.map(m -> new MemberView(
							m.userId(), m.email(), m.memberRole(),
							assignableByTarget.getOrDefault(m.userId(), List.of())
									.stream()
									.sorted(Comparator.comparingInt(RoleOrderSorter::getRoleSortValue))
									.toList()))
					.toList();

			req.setAttribute("workspace", workspace);
			req.setAttribute("members", memberViews);
			req.setAttribute("notes", notes);
			req.setAttribute("sortField", sortBy.name());
			req.setAttribute("sortDir", sortDir.name());

			attachRedirectErrors(req);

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
		} catch (SecurityException e) {
			LOGGER.log(Level.WARNING, "Workspace access denied: {0}", e.getMessage());
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
		} catch (TransactionException e) {
			LOGGER.log(Level.SEVERE, "Loading workspace detail failed: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			WorkspaceRoute route = workspaceRoute(req);
			long actorId = Servlets.currentUserId(req);
			long targetUserId = Long.parseLong(req.getParameter("targetUserId"));
			if (targetUserId <= 0)
				throw new IllegalArgumentException("Target user ID must be positive");

			Role newRole = Role.valueOf(req.getParameter("memberRole"));
			if (newRole == Role.OWNER) { // narrower guard: OWNER is never assignable
				resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
				return;
			}

			var services = (Services) getServletContext().getAttribute("services");
			var workspaceService = services.workspaceService();

			var workspaceOption = workspaceService.findByName(route.ownerId(), route.workspaceName());
			if (workspaceOption.isEmpty()) {
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			Workspace workspace = workspaceOption.orElseThrow();

			var command = new WorkspaceCommands.UpdateMemberRole(
					workspace.id(), targetUserId, newRole);
			boolean updated = workspaceService.updateMemberRole(actorId, command);
			if (!updated) {
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}

			resp.sendRedirect(req.getContextPath()
					+ "/workspaces/" + route.ownerId() + "/" + route.workspaceName().value() + "/notes");

		} catch (WorkspaceMembershipRequiredException e) {
			LOGGER.log(Level.WARNING,
					"Workspace membership required: userId={0}, workspaceId={1}",
					new Object[] { e.actorId(), e.workspaceId() });
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
		} catch (SecurityException e) {
			LOGGER.log(Level.WARNING, "Workspace role change denied: {0}", e.getMessage());
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
		} catch (BadWorkspaceNameException e) {
			LOGGER.log(Level.WARNING, "Invalid workspace name in request: {0}", req.getRequestURI());
			resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
		} catch (IllegalArgumentException e) {
			LOGGER.log(Level.WARNING, "Invalid workspace role-change request: {0}", req.getRequestURI());
			resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
		} catch (MalformedWorkspaceRouteException e) {
			LOGGER.log(Level.SEVERE, "Malformed WorkspaceRoute", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (TransactionException e) {
			LOGGER.log(Level.SEVERE, "Changing workspace member role failed: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (CannotAssignOwnerRoleException e) {
			LOGGER.log(Level.INFO, "User {0} tried to assign member's role to OWNER in {1}",
					new Object[] { e.actorId(), e.workspaceId() });
			redirectBackWithError(req, resp, "notPrivilegedEnough");
		} catch (WorkspaceAuthorizationException e) {
			LOGGER.log(Level.WARNING,
					"Workspace role change denied: workspaceId={0,number,#}, userId={1,number,#}, minimumRole={2}",
					new Object[] { e.workspaceId(), e.actorId(), e.minimumRole() });
			redirectBackWithError(req, resp, "notPrivilegedEnough");
		} catch (CannotChangeOwnRoleException e) {
			LOGGER.log(Level.INFO, "User {0} tried to change their own role", Servlets.currentUserId(req));
			redirectBackWithError(req, resp, "cannotChangeOwnRole");
		}
	}

	private static void redirectBackWithError(
			HttpServletRequest req, HttpServletResponse resp, String code)
			throws IOException {
		String existing = req.getQueryString();
		String errorParam = "error=" + URLEncoder.encode(code, StandardCharsets.UTF_8);
		String query = (existing == null || existing.isBlank())
				? errorParam
				: errorParam + "&" + existing;
		resp.sendRedirect(req.getRequestURI() + "?" + query);
	}

	private static void attachRedirectErrors(HttpServletRequest req) {
		String code = req.getParameter("error");
		if (code == null)
			return;
		String key = ERROR_CODES.get(code);
		if (key != null) {
			req.setAttribute("errors",
					List.of(Bundles.messages(req, key)));
		}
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
		if (ownerId <= 0)
			throw new MalformedWorkspaceRouteException("Owner user ID must be positive");
		return new WorkspaceRoute(ownerId, new WorkspaceName(parts[1]));
	}
}

record WorkspaceRoute(long ownerId, WorkspaceName workspaceName) {
}

class MalformedWorkspaceRouteException extends Exception {
	public MalformedWorkspaceRouteException(String message, Throwable cause) {
		super(message, cause);
	}

	public MalformedWorkspaceRouteException(String message) {
		super(message);
	}
}

class RoleOrderSorter {
	public static int getRoleSortValue(Role role) {
		return switch (role) {
			case READ_ONLY -> 0;
			case EDITOR -> 1;
			case ADMIN -> 2;
			case OWNER -> 3;
		};
	}

	private RoleOrderSorter() {
	}
}
