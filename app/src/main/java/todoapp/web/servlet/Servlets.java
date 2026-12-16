package todoapp.web.servlet;

import java.io.IOException;
import java.util.List;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class Servlets {
	private Servlets() {
	}

	public static void forwardWithErrors(HttpServletRequest req, HttpServletResponse resp,
			String view, List<String> errors)
			throws ServletException, IOException {
		req.setAttribute("errors", errors);
		req.getRequestDispatcher(view).forward(req, resp);
	}

	public static long currentUserId(HttpServletRequest req) {
		return (long) req.getSession(false).getAttribute("userId");
	}
}
