package todoapp.model.dto;

import java.sql.Timestamp;
import java.util.List;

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
				String memberRole,
				Timestamp joinedAt) {
		}

		public record AddWorkspaceMemberRequestDto(
				String email,
				String memberRole) {
		}

		public record UpdateWorkspaceMemberRoleRequestDto(
				String memberRole) {
		}

		private Workspaces() {
		}
	}

	public final class Notes {
		public record CreateNoteRequestDto(
				String title,
				String body,
				String description,
				Timestamp deadline,
				String priority,
				String status,
				List<String> tags) {
		}

		public record UpdateNoteRequestDto(
				String title,
				String body,
				String description,
				Timestamp deadline,
				String priority,
				String status,
				List<String> tags) {
		}

		public record NoteResponseDto(
				Long id,
				Long workspaceId,
				String title,
				String body,
				String description,
				Timestamp deadline,
				String priority,
				String status,
				Long createdBy,
				Timestamp createdAt,
				Timestamp updatedAt,
				List<Tags.TagResponseDto> tags) {
		}

		private Notes() {
		}
	}

	public final class Tags {
		public record CreateTagRequestDto(
				String tagName) {
		}

		public record TagResponseDto(
				Long id,
				Long workspaceId,
				String tagName) {
		}

		public record UpdateNoteTagsRequestDto(
				List<String> tagNames) {
		}

		private Tags() {
		}
	}

	private Dtos() {
	}
}
