package todoapp.domain.tag;

import java.util.List;

public record TagNameViolation(TagNameError error, List<Object> args) {
    public TagNameViolation {
        args = args == null ? List.of() : List.copyOf(args);
    }

    public static TagNameViolation of(TagNameError error, Object... args) {
        return new TagNameViolation(error, List.of(args));
    }
}
