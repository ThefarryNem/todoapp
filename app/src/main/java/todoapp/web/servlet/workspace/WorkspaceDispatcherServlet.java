package todoapp.web.servlet.workspace;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/workspaces/*")
public class WorkspaceDispatcherServlet extends HttpServlet {

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		dispatch(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		dispatch(req, resp);
	}

	private void dispatch(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		String pathInfo = req.getPathInfo();
		if (pathInfo == null || pathInfo.equals("/")) {
			resp.sendRedirect(req.getContextPath() + "/workspaces");
			return;
		}
		String[] parts = pathInfo.substring(1).split("/", -1);

		// /{owner}/{name} → canonical redirect to /notes
		if (parts.length == 2 && !parts[0].isBlank() && !parts[1].isBlank()) {
			resp.sendRedirect(req.getContextPath()
					+ "/workspaces/" + parts[0] + "/" + parts[1] + "/notes");
			return;
		}

		// /{owner}/{name}/notes
		if (parts.length == 3 && "notes".equals(parts[2])) {
			forwardNamed(req, resp, "workspace-detail");
			return;
		}

		// /{owner}/{name}/members
		if (parts.length == 3 && "members".equals(parts[2])) {
			forwardNamed(req, resp, "workspace-members");
			return;
		}

		// /{owner}/{name}/members/invite
		if (parts.length == 4 && "members".equals(parts[2]) && "invite".equals(parts[3])) {
			forwardNamed(req, resp, "workspace-members-invite");
			return;
		}

		// /{owner}/{name}/notes/new → note-new
		if (parts.length == 4 && "notes".equals(parts[2]) && "new".equals(parts[3])) {
			forwardNamed(req, resp, "note-new");
			return;
		}

		// /{owner}/{name}/notes/{number} → note-detail
		if (parts.length == 4 && "notes".equals(parts[2]) && isPositiveInt(parts[3])) {
			forwardNamed(req, resp, "note-detail");
			return;
		}

		if (parts.length == 5 && "notes".equals(parts[2])
				&& isPositiveInt(parts[3]) && "edit".equals(parts[4])) {
			forwardNamed(req, resp, "note-edit");
			return;
		}
		if (parts.length == 5 && "notes".equals(parts[2])
				&& isPositiveInt(parts[3]) && "delete".equals(parts[4])) {
			forwardNamed(req, resp, "note-delete");
			return;
		}

		resp.sendError(HttpServletResponse.SC_NOT_FOUND);
	}

	private static void forwardNamed(HttpServletRequest req, HttpServletResponse resp, String name)
			throws ServletException, IOException {
		var d = req.getServletContext().getNamedDispatcher(name);
		if (d == null) {
			throw new ServletException("No servlet named '" + name + "'");
		}
		d.forward(req, resp);
	}

	private static boolean isPositiveInt(String s) {
		try {
			return Integer.parseInt(s) > 0;
		} catch (NumberFormatException e) {
			return false;
		}
	}
}
