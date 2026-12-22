package todoapp.web.servlet.workspace;

import java.time.Instant;
import java.util.List;

import todoapp.domain.workspace.member.Role;

public record MemberView(
		long userId,
		String email,
		Role role,
		String joinedAtIso,
		List<Role> assignableRoles) {
}
