package todoapp.web.servlet;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import todoapp.AppContext.Services;
import todoapp.Dtos.Users.LoginRequestDto;
import todoapp.Dtos.Users.UserResponseDto;
import todoapp.service.AuthenticationException;
import todoapp.service.UserNotFoundException;
import todoapp.service.UserService;
import todoapp.web.Views;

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
			forwardWithErrors(req, resp,
					List.of(ResourceBundle.getBundle("MessagesBundle", req.getLocale())
							.getString("auth.error.requiredFields")));
			return;
		}

		Services services = (Services) getServletContext().getAttribute("services");
		UserService userService = services.userService();

		try {
			Optional<UserResponseDto> result = userService.verifyUserPassword(new LoginRequestDto(email, password));

			if (result.isEmpty()) {
				LOGGER.warning("Login failed: invalid credentials");
				forwardWithErrors(req, resp,
						List.of(ResourceBundle.getBundle("MessagesBundle", req.getLocale())
								.getString("auth.error.invalidCredentials")));
				return;
			}

			UserResponseDto user = result.get();
			LOGGER.log(Level.INFO, "Login succeeded for userId={0}", user.id());

			HttpSession session = req.getSession(true);
			req.changeSessionId();
			session.setAttribute("userId", user.id());

			resp.sendRedirect(req.getContextPath() + "/workspace");

		} catch (UserNotFoundException e) {
			LOGGER.fine("Login failed: invalid credentials");
			forwardWithErrors(req, resp,
					List.of(ResourceBundle.getBundle("MessagesBundle", req.getLocale())
							.getString("auth.error.invalidCredentials")));

		} catch (AuthenticationException e) {
			LOGGER.log(Level.SEVERE, String.format("Login failed for user=%d: %s", e.forUserId(), e.getMessage()), e);
			resp.sendRedirect(req.getContextPath() + "/error");

		} catch (SQLException | InterruptedException e) {
			if (e instanceof InterruptedException)
				Thread.currentThread().interrupt();
			LOGGER.log(Level.SEVERE, "Login failed due to database error", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}

	private void forwardWithErrors(HttpServletRequest req, HttpServletResponse resp,
			List<String> errors)
			throws ServletException, IOException {
		req.setAttribute("errors", errors);
		req.getRequestDispatcher(Views.LOGIN).forward(req, resp);
	}
}
