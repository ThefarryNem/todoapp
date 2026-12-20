package todoapp.persistence;

import java.util.Objects;

//really sad we didn't get to use this interface, i really enjoyed using it
public interface DatabaseEnum<T> {
	T databaseValue();

	static <TValue, TEnum extends Enum<TEnum> & DatabaseEnum<TValue>> TEnum fromDatabaseValue(Class<TEnum> enumType,
			TValue value) {
		for (TEnum enumValue : enumType.getEnumConstants()) {
			if (Objects.equals(enumValue.databaseValue(), value)) {
				return enumValue;
			}
		}
		throw new IllegalArgumentException(
				"No matching " + enumType.getSimpleName() + " value for: " + value);
	}
}
