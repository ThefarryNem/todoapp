package todoapp.flags;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collector;
import java.util.stream.Collectors;

import todoapp.flags.Flag.ArgumentMode;

public class CliFlagParser {
	private final List<Flag> registeredOptions;
	private final Map<String, Flag> registeredOptionsByLongName;

	public CliFlagParser(List<Flag> registeredFlags) {
		this.registeredOptions = registeredFlags;
		this.registeredOptionsByLongName = registeredFlags
				.stream()
				.collect(Collectors.toMap(flag -> flag.longName(), flag -> flag));

	}

	public String getHelpString() {
		var builder = new StringBuilder();

		builder.append("Supported flags:");
		builder.append(System.lineSeparator());
		int maxFlagLength = registeredOptions
				.stream()
				.mapToInt(flag -> flag.helpString().syntax().length())
				.max()
				.orElseThrow();

		var format = "  %-" + maxFlagLength + "s  %s%n";

		for (var flag : registeredOptions) {
			builder.append(String.format(
					format,
					flag.helpString().syntax(),
					flag.helpString().explanation()));
		}

		return builder.toString();
	}

	public ParsedFlags parseCliArgs(String[] args)
			throws UnexpectedFlagsException, FlagParseException {

		var switches = new LinkedHashSet<String>();
		var options = new LinkedHashMap<String, String>();

		for (int i = 0; i < args.length; i++) {
			String arg = args[i];

			if (!arg.startsWith("--") || arg.length() == 2) {
				throw new FlagParseException("Expected a --flag, got: " + arg);
			}

			int equalsIndex = arg.indexOf('=');
			boolean hasEquals = equalsIndex >= 0;

			String longName = hasEquals
					? arg.substring(2, equalsIndex)
					: arg.substring(2);

			Flag flag = registeredOptionsByLongName.get(longName);
			if (flag == null) {
				throw new UnexpectedFlagsException("--" + longName);
			}

			if (flag.argumentMode() == ArgumentMode.NONE) {
				if (hasEquals) {
					throw new FlagParseException(
							"--" + longName + " does not accept a value");
				}

				if (switches.contains(longName)) {
					throw new FlagParseException(
							"Flag provided more than once: --" + longName);
				}

				switches.add(longName);

				continue;
			}

			String value;
			if (hasEquals) {
				value = arg.substring(equalsIndex + 1);
			} else {
				if (i + 1 >= args.length || args[i + 1].startsWith("--")) {
					throw new FlagParseException(
							"--" + longName + " requires a value");
				}
				value = args[++i];
			}

			if (options.containsKey(longName)) {
				throw new FlagParseException(
						"Flag provided more than once: --" + longName);
			}
			options.put(longName, value);
		}

		return new ParsedFlags(switches, options);
	}
}
