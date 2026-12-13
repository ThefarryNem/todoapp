package todoapp.service;

import java.sql.SQLException;
import java.util.Optional;

import todoapp.Dtos.Users.LoginRequestDto;
import todoapp.Dtos.Users.RegisterRequestDto;
import todoapp.Dtos.Users.UserResponseDto;
import todoapp.dao.DuplicateEmailException;
import todoapp.dao.UserDao;

public class UserService {
	private final PasswordHasher passwordService;
	private final UserDao userDao;

	public UserService(PasswordHasher passwordVerifier, UserDao userDao) {
		this.passwordService = passwordVerifier;
		this.userDao = userDao;
	}

	public UserResponseDto registerUser(RegisterRequestDto request)
			throws SQLException, InterruptedException, DuplicateEmailException {
		var passwordCharArr = request.password().toCharArray();
		String hash = passwordService.hashPassword(passwordCharArr);

		return userDao.create(request, hash);
	}

	public Optional<UserResponseDto> verifyUserPassword(LoginRequestDto request)
			throws UserNotFoundException, SQLException, InterruptedException {
		var user = userDao.findUserWithCredentialsByEmail(request.email())
				.orElseThrow(() -> new UserNotFoundException(
						"Tried to verify password of user" + request.email() + ", but such user isn't registered"));

		var passwordCharArr = request.password().toCharArray();
		boolean matches = passwordService.verifyPassword(passwordCharArr, user.passwordHash());
		if (matches)
			return Optional.of(new UserResponseDto(user.id(), user.email(), user.createdAt()));

		return Optional.empty();
	}
}
