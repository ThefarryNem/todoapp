package todoapp.web.note;

import todoapp.domain.note.Status;

public final class StatusMapper {
	private StatusMapper() {
	}

	public static String toBundleKeyValue(Status s) {
		return switch (s) {
			case NOT_STARTED -> "note.status.notStarted";
			case IN_PROGRESS -> "note.status.inProgress";
			case COMPLETED -> "note.status.completed";
		};
	}
}
