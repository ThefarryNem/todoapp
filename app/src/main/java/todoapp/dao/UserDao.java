package todoapp.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

import todoapp.Dtos.Users.RegisterRequestDto;
import todoapp.Dtos.Users.UpdatePasswordHashRequestDto;
import todoapp.Dtos.Users.UserResponseDto;
import todoapp.Dtos.Users.UserWithCredentialsDto;
import todoapp.pool.ConnectionPool;

public class UserDao {
	private final ConnectionPool pool;

	public UserDao(ConnectionPool pool) {
		this.pool = pool;
	}

	public UserResponseDto create(
			RegisterRequestDto request,
			String passwordHash) throws SQLException, InterruptedException, DuplicateEmailException {
		String sql = """
				INSERT INTO users (email, password_hash)
				VALUES (?, ?)
				RETURNING id, email, created_at
				""";

		try (var connection = pool.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setString(1, request.email());
			statement.setString(2, passwordHash);

			try (var result = statement.executeQuery()) {
				if (!result.next()) {
					throw new SQLException("Creating user returned no row");
				}
				return mapUser(result);
			} catch (SQLException e) {
				if ("23505".equals(e.getSQLState())) {
					throw new DuplicateEmailException(request.email(), e);
				}
				throw e;
			}
		}
	}

	public void updatePasswordHash(UpdatePasswordHashRequestDto request) throws SQLException, InterruptedException {
		String sql = """
				UPDATE users
				SET password_hash = ?
				WHERE id = ? AND password_hash = ?
				""";
		try (var connection = pool.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {
			statement.setString(1, request.newHash().format());
			statement.setLong(2, request.id());
			statement.setString(3, request.oldHash());
			int updated = statement.executeUpdate();
			if (updated != 1) {
				throw new SQLException("expected 1 row updated for user " + request.id() + ", got " + updated);
			}
		}
	}

	public Optional<UserResponseDto> findById(long id) throws SQLException, InterruptedException {
		String sql = """
				SELECT id, email, created_at
				FROM users
				WHERE id = ?
				""";

		try (var connection = pool.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setLong(1, id);

			try (ResultSet result = statement.executeQuery()) {
				return result.next()
						? Optional.of(mapUser(result))
						: Optional.empty();
			}
		}
	}

	public Optional<UserWithCredentialsDto> findUserWithCredentialsByEmail(String email)
			throws SQLException, InterruptedException {
		String sql = """
				SELECT id, email, password_hash, created_at
				FROM users
				WHERE email = ?
				""";

		try (var connection = pool.getConnection();
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setString(1, email);

			try (ResultSet result = statement.executeQuery()) {
				if (!result.next()) {
					return Optional.empty();
				}

				return Optional.of(new UserWithCredentialsDto(
						result.getLong("id"),
						result.getString("email"),
						result.getString("password_hash"),
						result.getTimestamp("created_at")));
			}
		}
	}

	private static UserResponseDto mapUser(ResultSet result)
			throws SQLException {
		return new UserResponseDto(
				result.getLong("id"),
				result.getString("email"),
				result.getTimestamp("created_at"));
	}

}
