package todoapp.persistence.user;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;

import todoapp.persistence.SQLState;
import todoapp.persistence.user.UserData;
import todoapp.persistence.user.UserEntity;

public class UserDao {
	public UserEntity create(
			Connection connection,
			UserData.Create data)
			throws SQLException, DuplicateEmailException {
		String sql = """
				INSERT INTO users (email, password_hash)
				VALUES (?, ?)
				RETURNING id, email, created_at
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setString(1, data.email());
			statement.setString(2, data.passwordHash());

			try (var resultSet = statement.executeQuery()) {
				if (!resultSet.next()) {
					throw new SQLException("Creating user returned no row");
				}
				return map(resultSet);
			} catch (SQLException e) {
				if (SQLState.DUPLICATE_KEY.equals(e.getSQLState())) {
					throw new DuplicateEmailException(data.email(), e);
				}
				throw e;
			}
		}
	}

	public boolean updatePasswordHash(
			Connection connection,
			long id,
			UserData.UpdatePasswordHash data)
			throws SQLException {
		String sql = """
				UPDATE users
				SET password_hash = ?
				WHERE id = ? AND password_hash = ?
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setString(1, data.newHash());
			statement.setLong(2, id);
			statement.setString(3, data.oldHash());

			int updated = statement.executeUpdate();
			if (updated > 1) {
				throw new SQLException(
						"Expected at most 1 row updated while updating password_hash for user "
								+ id + ", got " + updated);
			}
			return updated == 1;
		}
	}

	public Optional<UserEntity> findById(
			Connection connection,
			long id)
			throws SQLException {
		String sql = """
				SELECT id, email, created_at
				FROM users
				WHERE id = ?
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setLong(1, id);

			try (var resultSet = statement.executeQuery()) {
				return resultSet.next()
						? Optional.of(map(resultSet))
						: Optional.empty();
			}
		}
	}

	public Optional<UserEntity> findByEmail(
			Connection connection,
			String email) throws SQLException {
		String sql = """
				SELECT id, email, created_at
				FROM users
				WHERE email = ?
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setString(1, email);

			try (var resultSet = statement.executeQuery()) {
				return resultSet.next()
						? Optional.of(map(resultSet))
						: Optional.empty();
			}
		}

	}

	public Optional<UserWithCredentialsEntity> findWithCredentialsByEmail(
			Connection connection,
			String email)
			throws SQLException {
		String sql = """
				SELECT id, email, password_hash, created_at
				FROM users
				WHERE email = ?
				""";

		try (var statement = connection.prepareStatement(sql)) {
			statement.setString(1, email);

			try (var resultSet = statement.executeQuery()) {
				if (!resultSet.next()) {
					return Optional.empty();
				}

				return Optional.of(new UserWithCredentialsEntity(
						resultSet.getLong("id"),
						resultSet.getString("email"),
						resultSet.getString("password_hash"),
						readInstant(resultSet, "created_at")));
			}
		}
	}

	private static UserEntity map(ResultSet result) throws SQLException {
		return new UserEntity(
				result.getLong("id"),
				result.getString("email"),
				readInstant(result, "created_at"));
	}

	private static Instant readInstant(ResultSet result, String column)
			throws SQLException {
		return result.getObject(column, OffsetDateTime.class).toInstant();
	}
}
