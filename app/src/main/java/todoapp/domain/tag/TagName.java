package todoapp.domain.tag;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class TagName {
    public static final int MAX_LENGTH = 32;

    private final String value;

    public TagName(String value) throws BadTagNameException {
        Objects.requireNonNull(value);

        String normalized = value.trim();
        List<TagNameViolation> errors = collectErrors(normalized);

        if (!errors.isEmpty()) {
            throw new BadTagNameException(errors, "Invalid tag name");
        }

        this.value = normalized;
    }

    public String value() {
        return value;
    }

    private static List<TagNameViolation> collectErrors(String value) {
        var errors = new ArrayList<TagNameViolation>();

        if (value.isBlank()) {
            errors.add(TagNameViolation.of(TagNameError.REQUIRED));
            return errors;
        }

        if (value.length() > MAX_LENGTH) {
            errors.add(TagNameViolation.of(TagNameError.TOO_LONG, MAX_LENGTH));
        }

        return errors;
    }
}
