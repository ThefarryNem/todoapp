package todoapp.web.note;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import todoapp.domain.note.Note;

public record NoteEditForm(
		String title,
		String body,
		String description,
		String deadline, // wall-clock string shown in the input
		String deadlineIso, // UTC ISO used by JS to populate the input
		String priority,
		String status,
		String expectedLastUpdatedAt) {

	public static NoteEditForm from(Note note) {
		return new NoteEditForm(
				note.title(),
				note.body(),
				note.description() == null ? "" : note.description(),
				note.deadline() == null ? "" : note.deadline().toString(),
				note.deadline() == null ? "" : note.deadline().toString(),
				note.priority().name(),
				note.status().name(),
				note.lastUpdatedAt().toString());
	}
}
