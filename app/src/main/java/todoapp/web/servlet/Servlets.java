package todoapp.web.servlet;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import todoapp.web.Bundles;

public class Servlets {
	private Servlets() {
	}

	public static void forwardWithErrors(HttpServletRequest req, HttpServletResponse resp,
			String view, List<String> errors)
			throws ServletException, IOException {
		req.setAttribute("errors", errors);
		req.getRequestDispatcher(view).forward(req, resp);
	}

	public static void forwardWithErrors(HttpServletRequest req,
			HttpServletResponse resp,
			String view,
			BundleResolver resolver,
			String... errorKeys)
			throws ServletException, IOException {
		forwardWithErrors(
				req,
				resp,
				view, Arrays.stream(errorKeys)
						.map(key -> resolver.resolve(req, key))
						.toList());
	}

	public static long currentUserId(HttpServletRequest req) {
		return (long) req.getSession(false).getAttribute("userId");
	}

	@FunctionalInterface
	public interface BundleResolver {
		String resolve(HttpServletRequest req, String key);

		BundleResolver MESSAGES = Bundles::messages;
	}
}
