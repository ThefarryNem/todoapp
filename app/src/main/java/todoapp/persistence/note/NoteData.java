package todoapp.persistence.note;

import java.time.Instant;

import jakarta.annotation.Nullable;
import todoapp.domain.note.Priority;
import todoapp.domain.note.Status;

public final class NoteData {
	private NoteData() {
	}

	public record Create(
			long workspaceId,
			String title,
			String body,
			@Nullable String description,
			@Nullable Instant deadline,
			Priority priority,
			Status status,
			long actorId) {
	}

	public record Update(
			String title,
			String body,
			@Nullable String description,
			@Nullable Instant deadline,
			Priority priority,
			Status status,
			long actorId) {
	}
}
