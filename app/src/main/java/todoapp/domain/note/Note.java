package todoapp.domain.note;

import java.time.Instant;
import java.util.Optional;

import jakarta.annotation.Nullable;

public record Note(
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
