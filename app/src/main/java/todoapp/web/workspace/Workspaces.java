package todoapp.web.workspace;

import java.time.Instant;

public final class Workspaces {
	public record WorkspaceResponseDto(
			long id,
			String workspaceName,
			long createdBy,
			Instant createdAt) {
	}

	public record WorkspaceMemberResponseDto(
			long workspaceId,
			long userId,
			String email,
			String memberRole,
			Instant joinedAt) {
	}

	private Workspaces() {
	}
}
