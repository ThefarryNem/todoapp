package todoapp;

import todoapp.flags.Flag;
import todoapp.flags.Flag.ArgumentMode;
import todoapp.flags.Flag.HelpString;

public enum CliOption {
	HELP("help", ArgumentMode.NONE, "--help", "Print this help list"),
	DEBUG("debug", ArgumentMode.NONE, "--debug", "Print detailed errors stderr"),
	SECRETS("secrets", ArgumentMode.REQUIRED, "--secrets[=]<FILE>", "Load database secrets from <FILE> in .env format"),
	CONFIG("config", ArgumentMode.REQUIRED, "--config[=]<FILE>", "Load configuration from <FILE> in .toml format");

	private final String longName;
	private final ArgumentMode argumentMode;
	private final String helpStringSyntax;
	private final String helpStringExplanation;

	CliOption(String longName, ArgumentMode argumentMode, String helpStringSyntax, String helpStringExplanation) {
		this.longName = longName;
		this.argumentMode = argumentMode;
		this.helpStringSyntax = helpStringSyntax;
		this.helpStringExplanation = helpStringExplanation;
	}

	String longName() {
		return longName;
	}

	String helpStringSyntax() {
		return helpStringSyntax;
	}

	String helpStringExplanation() {
		return helpStringExplanation;
	}

	public static Flag toFlag(CliOption option) {
		return new Flag(
				option.longName,
				option.argumentMode,
				new HelpString(option.helpStringSyntax, option.helpStringExplanation));
	}
}
