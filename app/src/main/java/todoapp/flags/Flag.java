package todoapp.flags;

public record Flag(String longName, ArgumentMode argumentMode, HelpString helpString) {
	public record HelpString(String syntax, String explanation) {
	};

	public enum ArgumentMode {
		REQUIRED,
		NONE
	}
}
