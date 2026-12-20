package todoapp.web.note;

import java.util.Locale;

import jakarta.servlet.http.HttpServletRequest;
import todoapp.domain.note.Priority;
import todoapp.web.note.PriorityParseException;
import todoapp.web.Bundles;

public final class PriorityMapper {
	private PriorityMapper() {

	}

	public static Priority fromBundleKeyString(Locale locale, String keyString) throws PriorityParseException {
		if (toBundleKeyValue(Priority.LOW).equals(Bundles.messages(locale, keyString))) {
			return Priority.LOW;
		} else {
			throw new PriorityParseException("No priority with key " + keyString);
		}
	}

	public static String toBundleKeyValue(Priority priority) {
		return switch (priority) {
			case LOW -> "note.priority.low";
			case MEDIUM -> "note.priority.medium";
			case HIGH -> "note.priority.high";
		};
	}
}
