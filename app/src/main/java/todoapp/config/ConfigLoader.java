package todoapp.config;

public interface ConfigLoader {
	AppConfig getConfig();

	String source();
}
