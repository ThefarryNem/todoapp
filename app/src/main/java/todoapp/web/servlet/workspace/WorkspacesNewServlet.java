package todoapp.web.servlet.workspace;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import todoapp.AppContext.Services;
import todoapp.domain.workspace.BadWorkspaceNameException;
import todoapp.domain.workspace.WorkspaceName;
import todoapp.domain.workspace.WorkspaceNameViolation;
import todoapp.persistence.transaction.TransactionException;
import todoapp.persistence.workspace.DuplicateWorkspaceException;
import todoapp.service.workspace.CorruptWorkspaceDataException;
import todoapp.service.workspace.WorkspaceCommands;
import todoapp.service.workspace.WorkspaceService;
import todoapp.web.Bundles;
import todoapp.web.Views;
import todoapp.web.servlet.Servlets;
import todoapp.web.servlet.Servlets.BundleResolver;

@WebServlet("/workspaces/new")
public class WorkspacesNewServlet extends HttpServlet {
	private static final Logger LOGGER = Logger.getLogger(WorkspacesNewServlet.class.getName());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		req.getRequestDispatcher(Views.WORKSPACE_NEW).forward(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		String rawName = req.getParameter("workspaceName");
		String name = Objects.requireNonNullElse(rawName, "").trim();

		WorkspaceName wName;

		try {
			wName = new WorkspaceName(name);
		} catch (BadWorkspaceNameException e) {
			LOGGER.log(
					Level.WARNING,
					"Creating new servlet rejected server-side after passing client validation: {0}",
					violationNames(null));

			Servlets.forwardWithErrors(
					req,
					resp,
					Views.WORKSPACE_NEW,
					Bundles.localizeWorkspaceNameViolations(null, req.getLocale()));
			return;
		}
		long userId = Servlets.currentUserId(req);
		Services services = (Services) getServletContext().getAttribute("services");
		WorkspaceService workspaceService = services.workspaceService();

		try {
			var command = new WorkspaceCommands.Create(wName);
			var workspace = workspaceService.createWorkspace(command, userId);

			LOGGER.log(Level.INFO, "Workspace created: id={0} by userId={1}",
					new Object[] { workspace.id(), userId });

			resp.sendRedirect(req.getContextPath() + "/workspaces");
		} catch (TransactionException e) {
			LOGGER.log(Level.SEVERE, "Workspace creation failed for userId=" + userId, e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (DuplicateWorkspaceException e) {
			LOGGER.log(Level.INFO,
					"user tried to create workspace with a non-unique name (userId={0,number,#}, workspaceName={1})",
					new Object[] { e.ofUserId(), e.workspaceName() });
			Servlets.forwardWithErrors(
					req,
					resp,
					Views.WORKSPACE_NEW,
					BundleResolver.MESSAGES,
					"auth.error.invalidCredentials");

		} catch (CorruptWorkspaceDataException e) {
			LOGGER.log(Level.SEVERE, "Workspace id=" + e.workspaceId()
					+ "name is invalid. This in particular is insane to have happened" + userId, e);
			resp.sendRedirect(req.getContextPath() + "/error");

		}
	}

	private static List<String> violationNames(List<WorkspaceNameViolation> violations) {
		return violations.stream().map(v -> v.error().name()).toList();
	}

}
