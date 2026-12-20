package todoapp.persistence.workspace.member;

import todoapp.domain.workspace.member.Role;

public final class WorkspaceMembersData {
	private WorkspaceMembersData() {
	}

	public record AddUser(
			long userId,
			Role role) {
	}

	public record UpdateRole(
			Role role) {
	}
}
