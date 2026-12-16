package todoapp.service;

import java.sql.SQLException;
import java.util.Optional;
import java.util.logging.Logger;

import todoapp.Dtos.Users.LoginRequestDto;
import todoapp.Dtos.Users.RegisterRequestDto;
import todoapp.Dtos.Users.UpdatePasswordHashRequestDto;
import todoapp.Dtos.Users.UserResponseDto;
import todoapp.dao.DuplicateEmailException;
import todoapp.dao.UserDao;
import todoapp.security.password.HashedPassword;
import todoapp.security.password.PasswordPolicy;
import todoapp.security.password.PasswordService;
import todoapp.security.password.PasswordValidationResult;

public class UserService {
	private final PasswordService passwordService;
	private final PasswordPolicy policy;
	private final UserDao userDao;

	public UserService(PasswordService passwordService, PasswordPolicy policy, UserDao userDao) {
		this.passwordService = passwordService;
		this.policy = policy;
		this.userDao = userDao;
	}

	public PasswordPolicy passwordPolicy() {
		return policy;
	}

	public UserResponseDto registerUser(RegisterRequestDto request)
			throws SQLException, InterruptedException, DuplicateEmailException, BadPasswordException {
		PasswordValidationResult result = policy.validate(request.password());
		if (!result.valid())
			throw new BadPasswordException("Password does not match criteria", result.errors());

		var passwordCharArr = request.password().toCharArray();

		HashedPassword hash = passwordService.hash(passwordCharArr);

		return userDao.create(request.email(), hash.format());
	}

	public Optional<UserResponseDto> verifyUserPassword(LoginRequestDto request)
			throws UserNotFoundException, SQLException, InterruptedException, AuthenticationException {
		var user = userDao.findUserWithCredentialsByEmail(request.email())
				.orElseThrow(() -> new UserNotFoundException(
						"Tried to verify password of user " + request.email() + ", but such user isn't registered"));

		var passwordCharArr = request.password().toCharArray();
		var match = passwordService.verify(passwordCharArr, user.passwordHash());
		return switch (match) {
			case MISMATCH -> Optional.empty();
			case MATCH -> Optional.of(new UserResponseDto(user.id(), user.email(), user.createdAt()));
			case MATCH_NEEDS_REHASH -> {
				userDao.updatePasswordHash(new UpdatePasswordHashRequestDto(user.id(),
						passwordService.hash(passwordCharArr), user.passwordHash()));
				yield Optional.of(new UserResponseDto(user.id(), user.email(), user.createdAt()));
			}
			case MALFORMED ->
				throw new AuthenticationException(user.id(),
						"Stored hash is malformed");
			case UNSUPPORTED_ALGORITHM -> throw new AuthenticationException(
					user.id(),
					"Stored hash used unsupported algorithm");
		};
	}
}
