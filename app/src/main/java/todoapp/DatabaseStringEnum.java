package todoapp;

public interface DatabaseStringEnum {
	String databaseName();

	static <E extends Enum<E> & DatabaseStringEnum> E valueOf(Class<E> enumType, String value) {
		for (E enumValue : enumType.getEnumConstants()) {
			if (enumValue.databaseName().equals(value)) {
				return enumValue;
			}
		}
		throw new IllegalArgumentException(
				"No matching " + enumType.getSimpleName() + " value for: " + value);
	}
}
