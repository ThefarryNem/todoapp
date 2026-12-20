package todoapp.web.workspace.member;

import java.sql.SQLException;

import todoapp.domain.workspace.member.Role;

public class RoleMapper {
	private RoleMapper() {
	}

	public static String toBundleKeyValue(Role role) {
		return switch (role) {
			case READ_ONLY -> "workspace.role.readOnly";
			case EDITOR -> "workspace.role.editor";
			case ADMIN -> "workspace.role.admin";
			case OWNER -> "workspace.role.owner";
		};
	}
}
