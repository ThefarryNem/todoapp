package todoapp;

public record TomcatConfig(int port) {
	public TomcatConfig {
		if (!(port >= 1 && port <= 65_535))
			throw new IllegalArgumentException("port must be in [1, 65535] but was " + port);
	}
}
