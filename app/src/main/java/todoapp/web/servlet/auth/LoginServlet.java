package todoapp.web.servlet.auth;

import java.io.IOException;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import todoapp.AppContext.Services;
import todoapp.persistence.transaction.TransactionException;
import todoapp.service.user.AuthenticationException;
import todoapp.service.user.UserCommands;
import todoapp.service.user.UserNotFoundException;
import todoapp.service.user.UserService;
import todoapp.web.Views;
import todoapp.web.servlet.Servlets;
import todoapp.web.servlet.Servlets.BundleResolver;

@WebServlet("/auth/login")
public class LoginServlet extends HttpServlet {
	private static final Logger LOGGER = Logger.getLogger(LoginServlet.class.getName());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		req.getRequestDispatcher(Views.LOGIN).forward(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		String email = req.getParameter("email");
		String password = req.getParameter("password");

		if (email == null || email.isBlank() || password == null || password.isEmpty()) {
			LOGGER.warning("Login rejected: required field missing");
			Servlets.forwardWithErrors(
					req,
					resp,
					Views.LOGIN,
					BundleResolver.MESSAGES,
					"auth.error,requiredFields");
			return;
		}

		Services services = (Services) getServletContext().getAttribute("services");
		UserService userService = services.userService();

		try {
			var command = new UserCommands.Login(email, password);
			var userOption = userService.verifyUserPassword(command);

			if (userOption.isEmpty()) {
				LOGGER.warning("Login failed: invalid credentials");
				Servlets.forwardWithErrors(
						req,
						resp,
						Views.LOGIN,
						BundleResolver.MESSAGES,
						"auth.error.invalidCredentials");
				return;
			}

			var user = userOption.orElseThrow();
			LOGGER.log(Level.INFO, "Login succeeded for userId={0}", user.id());

			HttpSession session = req.getSession(true);
			req.changeSessionId();
			session.setAttribute("userId", user.id());

			resp.sendRedirect(req.getContextPath() + "/workspaces");

		} catch (UserNotFoundException e) {
			LOGGER.info("Login failed: invalid credentials");
			Servlets.forwardWithErrors(
					req,
					resp,
					Views.LOGIN,
					BundleResolver.MESSAGES,
					"auth.error.invalidCredentials");

		} catch (AuthenticationException e) {
			LOGGER.log(
					Level.SEVERE,
					String.format("Login failed for user=%d: %s",
							e.forUserId(),
							e.getMessage()),
					e);
			resp.sendRedirect(req.getContextPath() + "/error");

		} catch (TransactionException e) {
			LOGGER.log(Level.SEVERE, "Login failed due to database error", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}
}
