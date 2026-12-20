package todoapp.persistence.workspace.member;

import java.time.Instant;

import todoapp.domain.workspace.member.Role;

public record WorkspaceMemberEntity(
		long workspaceId,
		long userId,
		String email,
		Role memberRole,
		Instant joinedAt) {
}
