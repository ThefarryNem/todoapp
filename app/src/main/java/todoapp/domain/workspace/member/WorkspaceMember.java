package todoapp.domain.workspace.member;

import java.time.Instant;

import todoapp.domain.workspace.member.Role;

public record WorkspaceMember(
		long workspaceId,
		long userId,
		String email,
		Role memberRole,
		Instant joinedAt) {
}
