package todoapp.service;

import java.sql.SQLException;
import java.util.Optional;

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
	private final UserDao userDao;

	public UserService(PasswordService passwordService, UserDao userDao) {
		this.passwordService = passwordService;
		this.userDao = userDao;
	}

	public UserResponseDto registerUser(RegisterRequestDto request)
			throws SQLException, InterruptedException, DuplicateEmailException, BadPasswordException {
		PasswordValidationResult result = PasswordPolicy.validate(request.password());
		if (!result.valid())
			throw new BadPasswordException("Password does not match criteria", result.errors());

		var passwordCharArr = request.password().toCharArray();

		HashedPassword hash = passwordService.hash(passwordCharArr);

		return userDao.create(request, hash.format());
	}

	public Optional<UserResponseDto> verifyUserPassword(LoginRequestDto request)
			throws UserNotFoundException, SQLException, InterruptedException, AuthenticationException {
		var user = userDao.findUserWithCredentialsByEmail(request.email())
				.orElseThrow(() -> new UserNotFoundException(
						"Tried to verify password of user" + request.email() + ", but such user isn't registered"));

		var passwordCharArr = request.password().toCharArray();
		var match = passwordService.verify(passwordCharArr, user.passwordHash());
		switch (match) {
			case MISMATCH:
				return Optional.empty();
			case MATCH:
				return Optional.of(new UserResponseDto(user.id(), user.email(), user.createdAt()));
			case MATCH_NEEDS_REHASH:
				userDao.updatePasswordHash(new UpdatePasswordHashRequestDto(user.id(),
						passwordService.hash(passwordCharArr), user.passwordHash()));
				return Optional.of(new UserResponseDto(user.id(), user.email(), user.createdAt()));
			default:
				throw new AuthenticationException("Failed to verify user's password");
		}
	}
}
