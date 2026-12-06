package careflow.service;

import careflow.model.User;

public class AuthService {
    private UserService userService;
    private User currentUser;

    public AuthService(UserService userService) {
        this.userService = userService;
    }

    // returns the user, or null if the username/password don't match
    public User login(String username, String password) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password is required.");
        }

        User user = userService.findByUsername(username);
        if (user == null || !user.getPassword().equals(password)) {
            return null;
        }
        if (!user.isActive()) {
            throw new IllegalArgumentException("This account is deactivated.");
        }

        currentUser = user;
        return user;
    }

    public void logout() {
        currentUser = null;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }
}