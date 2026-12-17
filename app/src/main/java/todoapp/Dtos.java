package todoapp;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

import todoapp.security.password.HashedPassword;
import todoapp.security.workspace.WorkspaceName;

public final class Dtos {
	public final class Users {
		public record RegisterRequestDto(
				String email,
				String password) {
		}

		public record LoginRequestDto(
				String email,
				String password) {
		}

		public record UserResponseDto(
				Long id,
				String email,
				Timestamp createdAt) {
		}

		public record UserWithCredentialsDto(
				long id,
				String email,
				String passwordHash,
				Timestamp createdAt) {
		}

		public record UpdatePasswordHashRequestDto(
				long id,
				HashedPassword newHash,
				String oldHash) {
		}

		private Users() {
		}
	}

	public final class Workspaces {
		public record CreateWorkspaceRequestDto(
				WorkspaceName workspaceName) {
		}

		public record UpdateWorkspaceRequestDto(
				String workspaceName) {
		}

		public record WorkspaceResponseDto(
				Long id,
				String workspaceName,
				long createdBy,
				Timestamp createdAt) {
		}

		public record WorkspaceMemberResponseDto(
				Long workspaceId,
				Long userId,
				String email,
				Role memberRole,
				Timestamp joinedAt) {
		}

		public record AddWorkspaceMemberRequestDto(
				long workspaceId,
				long userId,
				Role memberRole) {
		}

		public record UpdateWorkspaceMemberRoleRequestDto(
				String memberRole) {
		}

		public enum Role implements DatabaseStringEnum {
			READ_ONLY("read_only"),
			EDITOR("editor"),
			ADMIN("admin");

			private final String databaseName;

			private Role(String databaseName) {
				this.databaseName = databaseName;
			}

			@Override
			public String databaseName() {
				return databaseName;
			}
		}

		private Workspaces() {
		}
	}

	public final class Notes {
		public enum Priority implements DatabaseStringEnum {
			LOW("low"),
			MEDIUM("medium"),
			HIGH("high");

			private final String databaseName;

			private Priority(String databaseName) {
				this.databaseName = databaseName;
			}

			@Override
			public String databaseName() {
				return databaseName;
			}
		}

		public enum Status implements DatabaseStringEnum {
			NOT_STARTED("not_started"),
			IN_PROGRESS("in_progress"),
			COMPLETED("completed");

			private final String databaseName;

			private Status(String databaseName) {
				this.databaseName = databaseName;
			}

			@Override
			public String databaseName() {
				return databaseName;
			}
		}

		public record CreateNoteRequestDto(
				String title,
				String body,
				Optional<String> description,
				Optional<Timestamp> deadline,
				Priority priority,
				Status status,
				long createdById) {
		}

		public record UpdateNoteRequestDto(
				String title,
				String body,
				Optional<String> description,
				Optional<Timestamp> deadline,
				Priority priority,
				Status status,
				long updatedById) {
		}

		public record NoteResponseDto(
				long id,
				long workspaceId,
				String title,
				String body,
				Optional<String> description,
				Optional<Timestamp> deadline,
				Priority priority,
				Status status,
				long createdBy,
				Timestamp createdAt,
				long lastUpdatedBy,
				Timestamp updatedAt) {
		}

		private Notes() {
		}
	}

	public final class Tags {
		public record CreateTagRequestDto(
				long workspaceId,
				String tagName) {
		}

		public record TagResponseDto(
				long id,
				long workspaceId,
				String tagName) {
		}

		public record AddTagToNoteDto(
				long workspaceId,
				long tagId,
				long noteId) {
		}

		public record RemoveTagFromNoteDto(
				long workspaceId,
				long tagId,
				long noteId) {
		}

		public record UpdateNoteTagsDto(
				long workspaceId,
				List<Long> newTagIds,
				long noteId) {
		}

		private Tags() {
		}
	}

	private Dtos() {
	}
}
