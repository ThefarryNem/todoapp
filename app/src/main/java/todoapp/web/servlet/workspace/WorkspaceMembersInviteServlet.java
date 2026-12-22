package todoapp.web.servlet.workspace;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import todoapp.AppContext.Services;
import todoapp.domain.user.User;
import todoapp.domain.workspace.BadWorkspaceNameException;
import todoapp.domain.workspace.Workspace;
import todoapp.domain.workspace.WorkspaceName;
import todoapp.domain.workspace.member.Role;
import todoapp.domain.workspace.member.WorkspaceMember;
import todoapp.persistence.transaction.TransactionException;
import todoapp.persistence.workspace.member.UserAlreadyMemberException;
import todoapp.service.authorization.CannotAssignOwnerRoleException;
import todoapp.service.authorization.WorkspaceAuthorizationException;
import todoapp.service.authorization.WorkspaceMembershipRequiredException;
import todoapp.service.workspace.WorkspaceCommands;
import todoapp.web.Bundles;
import todoapp.web.Views;
import todoapp.web.servlet.Servlets;
import todoapp.web.workspace.Workspaces.WorkspaceMemberResponseDto;

@WebServlet(name = "workspace-members-invite", urlPatterns = "/WEB-INF/internal/workspace-members-invite")
public class WorkspaceMembersInviteServlet extends HttpServlet {

	private static final Logger LOGGER = Logger.getLogger(WorkspaceMembersInviteServlet.class.getName());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		try {
			InviteRoute route = inviteRoute(req);
			long actorId = Servlets.currentUserId(req);

			var services = (Services) getServletContext().getAttribute("services");
			var workspaceService = services.workspaceService();

			var workspaceOption = workspaceService.findByName(route.ownerId(), route.workspaceName());
			if (workspaceOption.isEmpty()) {
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			Workspace workspace = workspaceOption.orElseThrow();

			Role actorRole = actorRole(workspaceService, workspace.id(), actorId);
			List<Role> roles = invitableRoles(actorRole);

			if (roles.isEmpty()) {
				resp.sendError(HttpServletResponse.SC_FORBIDDEN);
				return;
			}

			renderForm(req, resp, workspace, roles, List.of());

		} catch (BadWorkspaceNameException e) {
			LOGGER.log(Level.WARNING, "Invalid workspace name in request: {0}", req.getRequestURI());
			resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
		} catch (MalformedInviteRouteException e) {
			LOGGER.log(Level.SEVERE, "Malformed invite route", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (WorkspaceMembershipRequiredException e) {
			LOGGER.log(Level.WARNING,
					"Workspace membership required: userId={0}, workspaceId={1}",
					new Object[] { e.actorId(), e.workspaceId() });
			resp.sendError(HttpServletResponse.SC_FORBIDDEN);
		} catch (TransactionException e) {
			LOGGER.log(Level.SEVERE, "Loading invite form failed: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		Workspace workspace = null;
		List<Role> roles = List.of();

		try {
			InviteRoute route = inviteRoute(req);
			long actorId = Servlets.currentUserId(req);

			var services = (Services) getServletContext().getAttribute("services");
			var workspaceService = services.workspaceService();

			var workspaceOption = workspaceService.findByName(route.ownerId(), route.workspaceName());
			if (workspaceOption.isEmpty()) {
				resp.sendError(HttpServletResponse.SC_NOT_FOUND);
				return;
			}
			workspace = workspaceOption.orElseThrow();

			Role actorRole = actorRole(workspaceService, workspace.id(), actorId);
			roles = invitableRoles(actorRole);

			if (roles.isEmpty()) {
				renderForm(req, resp, workspace, roles,
						List.of(Bundles.messages(req, "workspace.error.notPrivilegedEnough")));
				return;
			}

			String email = trimOrEmpty(req.getParameter("email"));
			String roleRaw = trimOrEmpty(req.getParameter("memberRole"));

			List<String> errors = new ArrayList<>();
			if (email.isEmpty()) {
				errors.add(Bundles.messages(req, "workspace.error.emailRequired"));
			}

			Role role = null;
			if (roleRaw.isEmpty()) {
				errors.add(Bundles.messages(req, "workspace.error.roleNotAllowed"));
			} else {
				try {
					role = Role.valueOf(roleRaw);
					if (!roles.contains(role)) {
						errors.add(Bundles.messages(req, "workspace.error.roleNotAllowed"));
					}
				} catch (IllegalArgumentException e) {
					errors.add(Bundles.messages(req, "workspace.error.roleNotAllowed"));
				}
			}

			if (!errors.isEmpty()) {
				renderForm(req, resp, workspace, roles, errors);
				return;
			}

			Optional<User> userOption = services.userService().findByEmail(email);
			if (userOption.isEmpty()) {
				renderForm(req, resp, workspace, roles,
						List.of(Bundles.messages(req, "workspace.error.userNotFound")));
				return;
			}

			User user = userOption.orElseThrow();
			var command = new WorkspaceCommands.AddMember(workspace.id(), user.id(), role);
			workspaceService.addMember(command, actorId);

			LOGGER.log(Level.INFO, "Member added: workspaceId={0}, userId={1}, actorId={2}",
					new Object[] { workspace.id(), user.id(), actorId });

			resp.sendRedirect(membersUrl(req, route));

		} catch (UserAlreadyMemberException e) {
			renderForm(req, resp, workspace, roles,
					List.of(Bundles.messages(req, "workspace.error.alreadyMember")));
		} catch (CannotAssignOwnerRoleException e) {
			renderForm(req, resp, workspace, roles,
					List.of(Bundles.messages(req, "workspace.error.notPrivilegedEnough")));
		} catch (WorkspaceAuthorizationException e) {
			renderForm(req, resp, workspace, roles,
					List.of(Bundles.messages(req, "workspace.error.notPrivilegedEnough")));
		} catch (WorkspaceMembershipRequiredException e) {
			renderForm(req, resp, workspace, roles,
					List.of(Bundles.messages(req, "workspace.error.notPrivilegedEnough")));
		} catch (BadWorkspaceNameException e) {
			LOGGER.log(Level.WARNING, "Invalid workspace name in request: {0}", req.getRequestURI());
			resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
		} catch (IllegalArgumentException e) {
			LOGGER.log(Level.WARNING, "Invalid invite request: {0}", req.getRequestURI());
			resp.sendError(HttpServletResponse.SC_BAD_REQUEST);
		} catch (MalformedInviteRouteException e) {
			LOGGER.log(Level.SEVERE, "Malformed invite route", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (TransactionException e) {
			LOGGER.log(Level.SEVERE, "Invite member failed: " + req.getRequestURI(), e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}

	private void renderForm(
			HttpServletRequest req,
			HttpServletResponse resp,
			Workspace workspace,
			List<Role> roles,
			List<String> errors) throws ServletException, IOException {
		req.setAttribute("workspace", workspace);
		req.setAttribute("roles", roles);
		req.setAttribute("errors", errors);
		req.getRequestDispatcher(Views.MEMBERS_INVITE).forward(req, resp);
	}

	private static Role actorRole(
			todoapp.service.workspace.WorkspaceService workspaceService,
			long workspaceId,
			long actorId)
			throws WorkspaceMembershipRequiredException, TransactionException {
		return workspaceService.listMembers(workspaceId, actorId).stream()
				.filter(m -> m.userId() == actorId)
				.map(WorkspaceMember::memberRole)
				.findFirst()
				.orElse(null);
	}

	private static List<Role> invitableRoles(Role actorRole) {
		if (actorRole == null)
			return List.of();
		return switch (actorRole) {
			case OWNER -> List.of(Role.READ_ONLY, Role.EDITOR, Role.ADMIN);
			case ADMIN -> List.of(Role.READ_ONLY, Role.EDITOR);
			case READ_ONLY, EDITOR -> List.of();
		};
	}

	private static String membersUrl(HttpServletRequest req, InviteRoute route) {
		return req.getContextPath()
				+ "/workspaces/" + route.ownerId()
				+ "/" + route.workspaceName().value()
				+ "/members";
	}

	private static String trimOrEmpty(String s) {
		return s == null ? "" : s.trim();
	}

	private record InviteRoute(long ownerId, WorkspaceName workspaceName) {
	}

	private static InviteRoute inviteRoute(HttpServletRequest req)
			throws BadWorkspaceNameException, MalformedInviteRouteException {
		String pathInfo = req.getPathInfo();
		if (pathInfo == null || !pathInfo.startsWith("/")) {
			throw new MalformedInviteRouteException("Missing or invalid path");
		}
		String[] parts = pathInfo.substring(1).split("/", -1);
		if (parts.length != 4
				|| parts[0].isBlank() || parts[1].isBlank()
				|| !"members".equals(parts[2])
				|| !"invite".equals(parts[3])) {
			throw new MalformedInviteRouteException("Expected /{ownerId}/{workspaceName}/members/invite");
		}
		long ownerId;
		try {
			ownerId = Long.parseLong(parts[0]);
		} catch (NumberFormatException e) {
			throw new MalformedInviteRouteException("Invalid owner user ID", e);
		}
		if (ownerId <= 0) {
			throw new MalformedInviteRouteException("Owner user ID must be positive");
		}
		return new InviteRoute(ownerId, new WorkspaceName(parts[1]));
	}
}

class MalformedInviteRouteException extends Exception {
	public MalformedInviteRouteException(String message) {
		super(message);
	}

	public MalformedInviteRouteException(String message, Throwable cause) {
		super(message, cause);
	}
}
