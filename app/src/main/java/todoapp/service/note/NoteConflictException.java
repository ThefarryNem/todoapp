package todoapp.service.note;

import todoapp.domain.note.Note;

public class NoteConflictException extends Exception {
	private final Note newsetNote;

	public Note newestNote() {
		return newsetNote;
	}

	public NoteConflictException(Note currentNote) {
		this.newsetNote = currentNote;
	}
}
