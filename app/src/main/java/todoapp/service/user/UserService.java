package todoapp.service.user;

import java.util.Arrays;
import java.util.Optional;

import todoapp.domain.user.User;
import todoapp.persistence.transaction.TransactionException;
import todoapp.persistence.transaction.TransactionManager;
import todoapp.persistence.user.DuplicateEmailException;
import todoapp.persistence.user.UserDao;
import todoapp.persistence.user.UserData;
import todoapp.persistence.user.UserEntity;
import todoapp.persistence.user.UserWithCredentialsEntity;
import todoapp.security.password.PasswordPolicy;
import todoapp.security.password.PasswordService;
import todoapp.security.password.PasswordService.MatchResult;
import todoapp.security.password.PasswordValidationResult;

public final class UserService {
	private final PasswordService passwordService;
	private final PasswordPolicy policy;

	private final UserDao userDao;

	private final TransactionManager transactionManager;

	public UserService(
			PasswordService passwordService,
			PasswordPolicy policy,
			UserDao userDao,
			TransactionManager transactionManager) {
		this.passwordService = passwordService;
		this.policy = policy;
		this.userDao = userDao;
		this.transactionManager = transactionManager;
	}

	public PasswordPolicy passwordPolicy() {
		return policy;
	}

	public User registerUser(UserCommands.Register command)
			throws DuplicateEmailException, BadPasswordException, TransactionException {
		PasswordValidationResult result = policy.validate(command.password());
		if (!result.valid()) {
			throw new BadPasswordException(
					result.errors());
		}

		char[] password = command.password().toCharArray();
		try {
			var hash = passwordService.hash(password);

			UserEntity entity = transactionManager
					.inTransaction(
							connection -> userDao.create(
									connection,
									new UserData.Create(command.email(), hash.format())));

			return toDomain(entity);
		} finally {
			Arrays.fill(password, '\0');
		}
	}

	public Optional<User> verifyUserPassword(UserCommands.Login command)
			throws UserNotFoundException, AuthenticationException, TransactionException {
		var userOption = transactionManager
				.inTransaction(
						connection -> userDao.findWithCredentialsByEmail(
								connection, command.email()));

		UserWithCredentialsEntity user = userOption.orElseThrow(
				() -> new UserNotFoundException());

		char[] password = command.password().toCharArray();
		try {
			MatchResult match = passwordService.verify(
					password, user.passwordHash());

			return switch (match) {
				case MISMATCH -> Optional.empty();
				case MATCH -> Optional.of(toDomain(user));
				case MATCH_NEEDS_REHASH -> {
					var newHash = passwordService.hash(password);

					boolean updated = transactionManager
							.inTransaction(
									connection -> userDao.updatePasswordHash(
											connection,
											user.id(),
											new UserData.UpdatePasswordHash(
													newHash.format(),
													user.passwordHash())));

					if (!updated) {
						throw new AuthenticationException(
								user.id(),
								"User credentials changed during authentication");
					}

					yield Optional.of(toDomain(user));
				}
				case MALFORMED -> throw new AuthenticationException(
						user.id(), "Stored hash is malformed");
				case UNSUPPORTED_ALGORITHM -> throw new AuthenticationException(
						user.id(), "Stored hash used unsupported algorithm");
			};
		} finally {
			Arrays.fill(password, '\0');
		}
	}

	public Optional<User> findById(long id) throws TransactionException {
		return transactionManager
				.inTransaction(connection -> userDao.findById(connection, id).map(UserService::toDomain));
	}

	public Optional<User> findByEmail(String email) throws TransactionException {
		return transactionManager
				.inTransaction(connection -> userDao.findByEmail(connection, email).map(UserService::toDomain));
	}

	private static User toDomain(UserEntity entity) {
		return new User(entity.id(), entity.email(), entity.createdAt());
	}

	private static User toDomain(UserWithCredentialsEntity entity) {
		return new User(entity.id(), entity.email(), entity.createdAt());
	}
}
