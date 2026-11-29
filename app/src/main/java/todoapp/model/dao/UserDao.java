package todoapp.model.dao;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;

import todoapp.Dtos.Users.RegisterRequestDto;
import todoapp.Dtos.Users.UserResponseDto;
import todoapp.pool.ConnectionPool;
import todoapp.pool.PooledConnection;

public class UserDao {
	private final ConnectionPool pool;
	private final int connectionTimeoutMs;

	public UserDao(ConnectionPool pool, int connectionTimeoutMs) {
		this.pool = pool;
		this.connectionTimeoutMs = connectionTimeoutMs;
	}

	public UserResponseDto create(
			RegisterRequestDto request,
			String passwordHash) throws SQLException, InterruptedException {
		String sql = """
				INSERT INTO users (email, password_hash)
				VALUES (?, ?)
				RETURNING id, email, created_at
				""";

		try (PooledConnection connection = pool.getConnection(connectionTimeoutMs);
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setString(1, request.email());
			statement.setString(2, passwordHash);

			try (ResultSet result = statement.executeQuery()) {
				if (!result.next()) {
					throw new SQLException("Creating user returned no row");
				}
				return mapUser(result);
			}
		}
	}

	public Optional<UserResponseDto> findById(long id) throws SQLException, InterruptedException {
		String sql = """
				SELECT id, email, created_at
				FROM users
				WHERE id = ?
				""";

		try (PooledConnection connection = pool.getConnection(connectionTimeoutMs);
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setLong(1, id);

			try (ResultSet result = statement.executeQuery()) {
				return result.next()
						? Optional.of(mapUser(result))
						: Optional.empty();
			}
		}
	}

	public Optional<CredentialRecord> findCredentialsByEmail(String email)
			throws SQLException, InterruptedException {
		String sql = """
				SELECT id, email, password_hash, created_at
				FROM users
				WHERE email = ?
				""";

		try (PooledConnection connection = pool.getConnection(connectionTimeoutMs);
				PreparedStatement statement = connection.prepareStatement(sql)) {

			statement.setString(1, email);

			try (ResultSet result = statement.executeQuery()) {
				if (!result.next()) {
					return Optional.empty();
				}

				return Optional.of(new CredentialRecord(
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

	public record CredentialRecord(
			long id,
			String email,
			String passwordHash,
			Timestamp createdAt) {
	}
}
