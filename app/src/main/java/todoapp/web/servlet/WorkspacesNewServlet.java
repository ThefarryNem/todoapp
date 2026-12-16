package todoapp.web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import todoapp.AppContext.Services;
import todoapp.Dtos.Workspaces.CreateWorkspaceRequestDto;
import todoapp.Dtos.Workspaces.WorkspaceResponseDto;
import todoapp.dao.DuplicateWorkspaceException;
import todoapp.service.WorkspaceService;
import todoapp.web.Bundles;
import todoapp.web.Views;
import todoapp.web.servlet.Servlets.BundleResolver;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;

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

		if (name.isBlank()) {
			LOGGER.warning("Workspace creation rejected: blank name");
			Servlets.forwardWithErrors(
					req,
					resp,
					Views.WORKSPACE_NEW,
					BundleResolver.MESSAGES,
					"workspace.error.nameRequired");
			return;
		}

		long userId = Servlets.currentUserId(req);
		Services services = (Services) getServletContext().getAttribute("services");
		WorkspaceService workspaceService = services.workspaceService();

		try {
			WorkspaceResponseDto created = workspaceService.createWorkspace(
					new CreateWorkspaceRequestDto(name), userId);

			LOGGER.log(Level.INFO, "Workspace created: id={0} by userId={1}",
					new Object[] { created.id(), userId });

			resp.sendRedirect(req.getContextPath() + "/workspaces");
		} catch (SQLException | InterruptedException e) {
			if (e instanceof InterruptedException)
				Thread.currentThread().interrupt();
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

		}
	}
}
