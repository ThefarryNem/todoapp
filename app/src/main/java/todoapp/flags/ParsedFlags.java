package todoapp.flags;

import java.util.Map;
import java.util.Set;

public record ParsedFlags(Set<String> switches, Map<String, String> options) {
}
