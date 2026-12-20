package todoapp.persistence.initializer;

public record SchemaInitializerConfig(
		boolean initialize,
		boolean eraseSchema,
		boolean populate) {
}
