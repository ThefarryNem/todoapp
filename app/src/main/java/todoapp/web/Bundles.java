package todoapp.web;

import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import jakarta.servlet.http.HttpServletRequest;
import todoapp.security.password.PasswordViolation;

public final class Bundles {
	private static final String MESSAGES = "MessagesBundle";

	private Bundles() {
	}

	public static ResourceBundle messages(Locale locale) {
		return ResourceBundle.getBundle(MESSAGES, locale);
	}

	public static ResourceBundle messages(HttpServletRequest req) {
		return messages(req.getLocale());
	}

	public static String messages(HttpServletRequest req, String key) {
		return messages(req).getString(key);
	}

	public static List<String> localizePasswordViolations(
			List<PasswordViolation> violations, Locale locale) {
		ResourceBundle bundle = messages(locale);
		return violations.stream()
				.map(violation -> new MessageFormat(
						bundle.getString(violation.error().messageKey()),
						locale)
						.format(violation.args().toArray()))
				.toList();
	}
}
