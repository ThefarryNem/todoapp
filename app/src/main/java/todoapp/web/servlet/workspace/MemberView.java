package todoapp.web.servlet.workspace;

import java.util.List;

import todoapp.domain.workspace.member.Role;

public record MemberView(
		long userId,
		String email,
		Role role,
		List<Role> assignableRoles) {
}
