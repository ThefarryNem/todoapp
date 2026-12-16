package todoapp;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

import todoapp.security.password.HashedPassword;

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
				String workspaceName) {
		}

		public record UpdateWorkspaceRequestDto(
				String workspaceName) {
		}

		public record WorkspaceResponseDto(
				Long id,
				String workspaceName,
				Long createdBy,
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

		public enum Role {
			read_only("read_only"),
			editor("editor"),
			admin("admin");

			private final String databaseName;

			Role(String databaseName) {
				this.databaseName = databaseName;
			}

			public String databaseName() {
				return databaseName;
			}
		}

		private Workspaces() {
		}
	}

	public final class Notes {
		public record CreateNoteRequestDto(
				String title,
				String body,
				Optional<String> description,
				Optional<Timestamp> deadline,
				String priority,
				String status,
				long createdById) {
		}

		public record UpdateNoteRequestDto(
				String title,
				String body,
				Optional<String> description,
				Optional<Timestamp> deadline,
				String priority,
				String status,
				long updatedById) {
		}

		public record NoteResponseDto(
				long id,
				long workspaceId,
				String title,
				String body,
				Optional<String> description,
				Optional<Timestamp> deadline,
				String priority,
				String status,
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
