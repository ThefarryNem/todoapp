package todoapp.service;

import todoapp.Dtos.Users.LoginRequestDto;
import todoapp.Dtos.Users.RegisterRequestDto;
import todoapp.dao.UserDao;

public class UserService {
	private final PasswordHasher passwordService;
	private final UserDao userDao;

	public UserService(PasswordHasher passwordVerifier, UserDao userDao) {
		this.passwordService = passwordVerifier;
		this.userDao = userDao;
	}

	public void RegisterUser(RegisterRequestDto request)
			throws Exception {
		var passwordCharArr = request.password().toCharArray();
		String hash = passwordService.hashPassword(passwordCharArr);

		userDao.create(request, hash);
	}

	public boolean VerifyUserPassword(LoginRequestDto request) throws Exception {
		String storedPasshwordHashOpt = userDao.findUserWithCredentialsByEmail(request.email())
				.orElseThrow(() -> new UserNotFoundException(
						"Tried to verify password of user" + request.email() + ", but such user isn't registered"))
				.passwordHash();

		var passwordCharArr = request.password().toCharArray();
		boolean matches = passwordService.verifyPassword(passwordCharArr, storedPasshwordHashOpt);
		return matches;
	}
}

class UserNotFoundException extends Exception {
	public UserNotFoundException(String message) {
		super(message);
	}
}
