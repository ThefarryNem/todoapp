package todoapp.web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import todoapp.AppContext.Services;
import todoapp.Dtos.Workspaces.WorkspaceResponseDto;
import todoapp.service.WorkspaceService;
import todoapp.web.Views;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/workspaces")
public class WorkspacesServlet extends HttpServlet {
	private static final Logger LOGGER = Logger.getLogger(WorkspacesServlet.class.getName());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		long userId = (long) req.getSession(false).getAttribute("userId");

		Services services = (Services) getServletContext().getAttribute("services");
		WorkspaceService workspaceService = services.workspaceService();

		try {
			List<WorkspaceResponseDto> workspaces = workspaceService.listWorkspacesForUser(userId);
			req.setAttribute("workspaces", workspaces);
			req.getRequestDispatcher(Views.WORKSPACES).forward(req, resp);
		} catch (SQLException | InterruptedException e) {
			if (e instanceof InterruptedException)
				Thread.currentThread().interrupt();
			LOGGER.log(Level.SEVERE, "Failed to list workspaces for userId=" + userId, e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}
}
