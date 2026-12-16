package todoapp.web.servlet;

import java.io.IOException;
import java.sql.SQLException;
import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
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
import todoapp.Dtos.Users.RegisterRequestDto;
import todoapp.Dtos.Users.UserResponseDto;
import todoapp.dao.DuplicateEmailException;
import todoapp.security.password.PasswordPolicy;
import todoapp.security.password.PasswordValidationResult;
import todoapp.security.password.PasswordViolation;
import todoapp.service.BadPasswordException;
import todoapp.service.UserService;
import todoapp.web.Views;

@WebServlet("/auth/register")
public class RegisterServlet extends HttpServlet {
	private static final Logger LOGGER = Logger.getLogger(RegisterServlet.class.getName());

	@Override
	protected void doGet(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		req.getRequestDispatcher(Views.REGISTER).forward(req, resp);
	}

	@Override
	protected void doPost(HttpServletRequest req, HttpServletResponse resp)
			throws ServletException, IOException {
		String email = req.getParameter("email");
		String password = req.getParameter("password");

		if (email == null || email.isBlank() || password == null || password.isEmpty()) {
			LOGGER.warning("Registration rejected: required field missing");
			forwardWithErrors(req, resp, List.of(ResourceBundle.getBundle("MessagesBundle", req.getLocale())
					.getString("auth.error.requiredFields")));
			return;
		}

		Services services = (Services) getServletContext().getAttribute("services");
		UserService userService = services.userService();

		PasswordPolicy policy = userService.passwordPolicy();
		PasswordValidationResult result = policy.validate(password);
		if (!result.valid()) {
			LOGGER.log(Level.WARNING, "Registration rejected: password policy violation {0}",
					violationNames(result.errors()));
			forwardWithErrors(req, resp, localize(result.errors(), req.getLocale()));
			return;
		}

		try {
			UserResponseDto user = userService.registerUser(new RegisterRequestDto(email, password));

			LOGGER.log(Level.INFO, "Registration succeeded for userId={0}", user.id());

			// Auto-login after registration.
			HttpSession session = req.getSession(true);
			req.changeSessionId();
			session.setAttribute("userId", user.id());

			resp.sendRedirect(req.getContextPath() + "/workspace");

		} catch (DuplicateEmailException e) {
			LOGGER.info("Registration rejected: duplicate email");
			forwardWithErrors(req, resp, List.of(ResourceBundle.getBundle("MessagesBundle", req.getLocale())
					.getString("auth.error.emailAlreadyRegistered")));
		} catch (BadPasswordException e) {
			// normally caught by pre-validation, but do this just in case
			LOGGER.log(Level.WARNING, "Registration rejected by service: password policy violation {0}",
					violationNames(e.errors()));
			forwardWithErrors(req, resp, localize(e.errors(), req.getLocale()));
		} catch (SQLException | InterruptedException e) {
			if (e instanceof InterruptedException) {
				Thread.currentThread().interrupt();
			}
			LOGGER.log(Level.SEVERE, "Registration failed due to database error", e);
			resp.sendRedirect(req.getContextPath() + "/error");
		}
	}

	private static List<String> violationNames(List<PasswordViolation> violations) {
		return violations.stream().map(v -> v.error().name()).toList();
	}

	private List<String> localize(List<PasswordViolation> violations, Locale locale) {
		ResourceBundle bundle = ResourceBundle.getBundle("MessagesBundle", locale);
		return violations.stream()
				.map(v -> new MessageFormat(
						bundle.getString(v.error().messageKey()), locale)
						.format(v.args().toArray()))
				.toList();
	}

	private void forwardWithErrors(HttpServletRequest req, HttpServletResponse resp,
			List<String> errors)
			throws ServletException, IOException {
		req.setAttribute("errors", errors);
		req.getRequestDispatcher(Views.REGISTER).forward(req, resp);
	}
}
