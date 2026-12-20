package todoapp.service.note;

public class NoteNotFoundException extends Exception {
	private final long noteId;

	public long noteId() {
		return noteId;
	}

	public NoteNotFoundException(long noteId) {
		this.noteId = noteId;
	}
}
