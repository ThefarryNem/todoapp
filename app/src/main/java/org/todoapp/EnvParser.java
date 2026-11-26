package org.todoapp;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class EnvParser {
	private final Map<String, String> envProperties;

	public EnvParser(String envFilepath) throws IOException {
		envProperties = parseEnvFile(envFilepath);
	}

	public String getEnv(String key) {
		return envProperties.get(key);
	}

	private Map<String, String> parseEnvFile(String filename) throws IOException {
		var pathObj = Paths.get(filename);
		List<String> lines = Files.readAllLines(pathObj);

		var envProperties = lines.stream()
				.map(str -> str.split("=", 2))
				.collect(Collectors.toMap(
						arr -> arr[0],
						arr -> arr[1],
						(existing, replacement) -> replacement // keep the last value
				));
		return envProperties;
	}
}
