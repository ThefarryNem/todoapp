package todoapp.persistence.workspace.member;

import java.sql.SQLException;

import todoapp.domain.workspace.member.Role;

public class RoleMapper {
	private RoleMapper() {
	}

	public static String toDatabaseValue(Role role) {
		return switch (role) {
			case READ_ONLY -> "read_only";
			case EDITOR -> "editor";
			case ADMIN -> "admin";
			case OWNER -> "owner";
		};
	}

	public static Role fromDatabaseValue(String value) throws SQLException {
		return switch (value) {
			case "read_only" -> Role.READ_ONLY;
			case "editor" -> Role.EDITOR;
			case "admin" -> Role.ADMIN;
			case "owner" -> Role.OWNER;
			default -> throw new SQLException("Unknown workspace role in database: " + value);
		};
	}

	public static int getSortValue(Role role) {
		return switch (role) {
			case READ_ONLY -> 0;
			case EDITOR -> 1;
			case ADMIN -> 2;
			case OWNER -> 3;
		};
	}

}
