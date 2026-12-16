package todoapp.web.filter;

import java.io.IOException;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebFilter("/*")
public class AuthFilter implements Filter {
	@Override
	public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
			throws IOException, ServletException {
		HttpServletRequest request = (HttpServletRequest) req;
		HttpServletResponse response = (HttpServletResponse) res;

		String contextPath = request.getContextPath(); // "" for your root context
		String path = request.getRequestURI().substring(contextPath.length());

		HttpSession session = request.getSession(false);
		boolean loggedIn = session != null && session.getAttribute("userId") != null;

		// Root: redirect based on auth state
		if (path.equals("/")) {
			response.sendRedirect(contextPath + (loggedIn ? "/workspaces" : "/auth/login"));
			return;
		}

		// Protect the workspace area
		if (path.startsWith("/workspaces") && !loggedIn) {
			response.sendRedirect(contextPath + "/auth/login");
			return;
		}

		chain.doFilter(req, res);
	}
}
