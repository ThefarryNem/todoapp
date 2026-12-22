package todoapp.web.servlet.workspace;

import java.io.IOException;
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
import todoapp.domain.workspace.member.WorkspaceMember;
import todoapp.persistence.transaction.TransactionException;
import todoapp.service.authorization.CannotAssignOwnerRoleException;
import todoapp.service.authorization.CannotChangeOwnRoleException;
import todoapp.service.authorization.WorkspaceAuthorizationException;
import todoapp.service.authorization.WorkspaceMembershipRequiredException;
import todoapp.service.workspace.WorkspaceCommands;
import todoapp.web.Bundles;
import todoapp.web.Views;
import todoapp.web.servlet.Servlets;
import todoapp.web.workspace.Workspaces.WorkspaceMemberResponseDto;

@WebServlet(name = "workspace-members", urlPatterns = "/WEB-INF/internal/workspace-members")
public class WorkspaceMembersServlet extends HttpServlet {

	private static final Logger LOGGER = Logger.getLogger(WorkspaceMembersServlet.class.getName());

	private static final Map<String, String> ERROR_CODES = Map.of(
			"cannotChangeOwnRole", "workspace.error.cannotChangeOwnRole",
			"notPrivilegedEnough", "workspace.error.notPrivilegedEnough");

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			var services = (Services) getServletContext().getAttribute("services");
			var workspaceService = services.workspaceService();

			MembersRoute route = membersRoute(req);
			long actorId = Servlets.currentUserId(req);

			var workspaceOption = workspaceService.findByName(route.ownerId(), route.workspaceName());
			if (workspaceOption.isEmpty()) {
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			Workspace workspace = workspaceOption.orElseThrow();

			var members = workspaceService.listMembers(workspace.id(), actorId);

			Map<Long, List<Role>> assignableByTarget = workspaceService.getAssignableRolesForAllMembers(workspace.id(),
					actorId);

			Role actorRole = members.stream()
					.filter(m -> m.userId() == actorId)
					.map(WorkspaceMember::memberRole)
					.findFirst()
					.orElse(null);

			boolean canManageMembers = actorRole == Role.ADMIN || actorRole == Role.OWNER;

			List<MemberView> memberViews = members.stream()
					.map(m -> new MemberView(
							m.userId(),
							m.email(),
							m.memberRole(),
							m.joinedAt().toString(),
							assignableByTarget.getOrDefault(m.userId(), List.of())))
					.toList();

			req.setAttribute("workspace", workspace);
			req.setAttribute("members", memberViews);
			req.setAttribute("canManageMembers", canManageMembers);
			req.setAttribute("canAddMember", canManageMembers);

			attachRedirectErrors(req);

			req.getRequestDispatcher(Views.MEMBERS).forward(req, resp);

		} catch (BadWorkspaceNameException e) {
			LOGGER.log(Level.WARNING, "Invalid workspace name in request: {0}", req.getRequestURI());
			resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
		} catch (IllegalArgumentException e) {
			LOGGER.log(Level.WARNING, "Invalid members request: {0}", req.getRequestURI());
			resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
		} catch (MalformedMembersRouteException e) {
			LOGGER.log(Level.SEVERE, "Malformed members route", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (WorkspaceMembershipRequiredException e) {
			LOGGER.log(Level.WARNING,
					"Workspace membership required: userId={0}, workspaceId={1}",
					new Object[] { e.actorId(), e.workspaceId() });
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
		} catch (TransactionException e) {
			LOGGER.log(Level.SEVERE, "Loading workspace members failed: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			MembersRoute route = membersRoute(req);
			long actorId = Servlets.currentUserId(req);

			var services = (Services) getServletContext().getAttribute("services");
			var workspaceService = services.workspaceService();

			var workspaceOption = workspaceService.findByName(route.ownerId(), route.workspaceName());
			if (workspaceOption.isEmpty()) {
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			Workspace workspace = workspaceOption.orElseThrow();

			String action = req.getParameter("action");
			if (action == null) {
				resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
				return;
			}

			switch (action) {
				case "changeRole" -> handleChangeRole(req, resp, workspaceService, workspace, actorId, route);
				case "remove" -> handleRemove(req, resp, workspaceService, workspace, actorId, route);
				default -> resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
			}

		} catch (CannotChangeOwnRoleException e) {
			LOGGER.log(Level.INFO, "User {0} tried to change their own role",
					Servlets.currentUserId(req));
			redirectBackWithError(req, resp, "cannotChangeOwnRole");
		} catch (CannotAssignOwnerRoleException e) {
			LOGGER.log(Level.INFO, "Attempt to assign OWNER role or touch owner: {0}", e.getMessage());
			redirectBackWithError(req, resp, "notPrivilegedEnough");
		} catch (WorkspaceAuthorizationException e) {
			LOGGER.log(Level.WARNING,
					"Workspace members action denied: workspaceId={0}, userId={1}, minimumRole={2}",
					new Object[] { e.workspaceId(), e.actorId(), e.minimumRole() });
			redirectBackWithError(req, resp, "notPrivilegedEnough");
		} catch (WorkspaceMembershipRequiredException e) {
			LOGGER.log(Level.WARNING,
					"Workspace membership required: userId={0}, workspaceId={1}",
					new Object[] { e.actorId(), e.workspaceId() });
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
		} catch (BadWorkspaceNameException e) {
			LOGGER.log(Level.WARNING, "Invalid workspace name in request: {0}", req.getRequestURI());
			resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
		} catch (IllegalArgumentException e) {
			LOGGER.log(Level.WARNING, "Invalid members action request: {0}", req.getRequestURI());
			resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
		} catch (MalformedMembersRouteException e) {
			LOGGER.log(Level.SEVERE, "Malformed members route", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (TransactionException e) {
			LOGGER.log(Level.SEVERE, "Changing workspace members failed: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}

	private void handleChangeRole(
			HttpServletRequest req,
			HttpServletResponse resp,
			todoapp.service.workspace.WorkspaceService workspaceService,
			Workspace workspace,
			long actorId,
			MembersRoute route) throws WorkspaceMembershipRequiredException, CannotAssignOwnerRoleException,
			CannotChangeOwnRoleException, WorkspaceAuthorizationException, TransactionException, IOException {
		long targetUserId = Long.parseLong(req.getParameter("targetUserId"));
		Role newRole = Role.valueOf(req.getParameter("memberRole"));

		var command = new WorkspaceCommands.UpdateMemberRole(workspace.id(), targetUserId, newRole);
		boolean updated = workspaceService.updateMemberRole(actorId, command);
		if (!updated) {
			resp.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}

		resp.sendRedirect(membersUrl(req, route));
	}

	private void handleRemove(
			HttpServletRequest req,
			HttpServletResponse resp,
			todoapp.service.workspace.WorkspaceService workspaceService,
			Workspace workspace,
			long actorId,
			MembersRoute route) throws WorkspaceMembershipRequiredException, WorkspaceAuthorizationException,
			TransactionException, IOException {
		long targetUserId = Long.parseLong(req.getParameter("targetUserId"));

		boolean removed = workspaceService.removeMember(workspace.id(), actorId, targetUserId);
		if (!removed) {
			resp.sendError(HttpServletResponse.SC_NOT_FOUND);
			return;
		}

		resp.sendRedirect(membersUrl(req, route));
	}

	private static String membersUrl(HttpServletRequest req, MembersRoute route) {
		return req.getContextPath()
				+ "/workspaces/" + route.ownerId()
				+ "/" + route.workspaceName().value()
				+ "/members";
	}

	private static void redirectBackWithError(
			HttpServletRequest req, HttpServletResponse resp, String code)
			throws IOException {
		resp.sendRedirect(req.getRequestURI() + "?error=" + code);
	}

	private static void attachRedirectErrors(HttpServletRequest req) {
		String code = req.getParameter("error");
		if (code == null)
			return;
		String key = ERROR_CODES.get(code);
		if (key != null) {
			req.setAttribute("errors", List.of(Bundles.messages(req, key)));
		}
	}

	private record MembersRoute(long ownerId, WorkspaceName workspaceName) {
	}

	private static MembersRoute membersRoute(HttpServletRequest req)
			throws BadWorkspaceNameException, MalformedMembersRouteException {
		String pathInfo = req.getPathInfo();
		if (pathInfo == null || !pathInfo.startsWith("/")) {
			throw new MalformedMembersRouteException("Missing or invalid path");
		}
		String[] parts = pathInfo.substring(1).split("/", -1);
		if (parts.length != 3
				|| parts[0].isBlank() || parts[1].isBlank()
				|| !"members".equals(parts[2])) {
			throw new MalformedMembersRouteException("Expected /{ownerId}/{workspaceName}/members");
		}
		long ownerId;
		try {
			ownerId = Long.parseLong(parts[0]);
		} catch (NumberFormatException e) {
			throw new MalformedMembersRouteException("Invalid owner user ID", e);
		}
		if (ownerId <= 0) {
			throw new MalformedMembersRouteException("Owner user ID must be positive");
		}
		return new MembersRoute(ownerId, new WorkspaceName(parts[1]));
	}
}

class MalformedMembersRouteException extends Exception {
	public MalformedMembersRouteException(String message) {
		super(message);
	}

	public MalformedMembersRouteException(String message, Throwable cause) {
		super(message, cause);
	}
}
