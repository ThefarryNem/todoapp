package todoapp.persistence.note;

import java.time.Instant;
import jakarta.annotation.Nullable;
import todoapp.domain.note.Priority;
import todoapp.domain.note.Status;

public record NoteEntity(
		long id,
		long workspaceId,
		int noteNumber,
		String title,
		String body,
		@Nullable String description,
		@Nullable Instant deadline,
		Priority priority,
		Status status,
		long createdById,
		Instant createdAt,
		Instant lastUpdatedAt,
		long lastUpdatedById) {
}
