package todoapp.service.user;

import todoapp.security.password.HashedPassword;

public final class UserCommands {
    private UserCommands() {}

    public record Register(String email, String password) {}

    public record Login(String email, String password) {}

    public record UpdatePasswordHash(
            long id,
            HashedPassword newHash,
            String oldHash) {}
}