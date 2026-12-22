package todoapp.flags;

import java.util.List;

public class UnexpectedFlagsException extends Exception {
	private final String unexpectedFlags;

	public String unexpectedFlags() {
		return unexpectedFlags;
	}

	public UnexpectedFlagsException(String unexpectedFlag) {
		this.unexpectedFlags = unexpectedFlag;
	}
}
