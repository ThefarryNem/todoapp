package todoapp.web.servlet.workspace;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import todoapp.AppContext.Services;
import todoapp.domain.workspace.*;
import todoapp.persistence.transaction.TransactionException;
import todoapp.service.workspace.CorruptWorkspaceDataException;
import todoapp.service.workspace.WorkspaceService;
import todoapp.web.Views;
import todoapp.web.servlet.Servlets;

import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/workspaces")
public class WorkspacesServlet extends HttpServlet {
	private static final Logger LOGGER = Logger.getLogger(WorkspacesServlet.class.getName());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		var userId = Servlets.currentUserId(req);
		Services services = (Services) getServletContext().getAttribute("services");
		WorkspaceService workspaceService = services.workspaceService();

		try {
			var workspaces = workspaceService.listWorkspacesForUser(userId);
			req.setAttribute("workspaces", workspaces.workspaces());
			req.getRequestDispatcher(Views.WORKSPACES).forward(req, resp);
		} catch (TransactionException e) {
			LOGGER.log(Level.SEVERE, "Failed to list workspaces for userId=" + userId, e);
			resp.sendRedirect(req.getContextPath() + "/error");
		} catch (CorruptWorkspaceDataException e) {
			LOGGER.log(Level.SEVERE, "Workspace id=" + e.workspaceId() + " has invalid name", e);
			e.printStackTrace();
		}

	}
}
