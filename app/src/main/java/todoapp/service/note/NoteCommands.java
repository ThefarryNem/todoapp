package todoapp.service.note;

import java.time.Instant;

import jakarta.annotation.Nullable;
import todoapp.domain.note.Priority;
import todoapp.domain.note.Status;

public class NoteCommands {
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

	private NoteCommands() {
	}
}
