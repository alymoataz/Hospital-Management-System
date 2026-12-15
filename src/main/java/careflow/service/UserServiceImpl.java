package careflow.service;

import careflow.model.Identifiable;
import careflow.model.Role;
import careflow.model.User;
import careflow.storage.FileHandler;
import careflow.util.StorageException;
import careflow.util.UnauthorizedException;

import java.io.Serializable;
import java.util.ArrayList;

public class UserServiceImpl implements UserService {
    private ArrayList<User> users;

    public UserServiceImpl() {
        users = FileHandler.load("users");
    }

    // first run only: one account per role
    public void createDefaultAdmin() {
        if (!users.isEmpty()) { // if list isnt empty return
            return;
        }
        ArrayList<User> old = new ArrayList<User>(users);

        User admin = new User("admin", "admin123", Role.ADMIN);
        admin.setId(FileHandler.nextId("ADMIN", users));
        users.add(admin);

        try {
            FileHandler.save("users", users);
        } catch (StorageException e) {
            users = old;
            throw e; // to be catched in another try catch block in other method
        }
    }

    @Override
    public User addUser(User currentUser, String username, String password, Role role) {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password is required.");
        }
        if (role == null) {
            throw new IllegalArgumentException("Role is required.");
        }
        if (role == Role.ADMIN) {
            throw new IllegalArgumentException("There can only be one admin account.");
        }
        if (findByUsername(username) != null) {
            throw new IllegalArgumentException("Username already exists.");
        }

        ArrayList<User> old = new ArrayList<User>(users);
        User user = new User(username, password, role);
        user.setId(FileHandler.nextId(role.name(), users));
        users.add(user);
        try {
            FileHandler.save("users", users);
        } catch (StorageException e) {
            users = old;
            throw e;
        }
        return user;
    }

    @Override
    public void changePassword(User currentUser, User user, String newPassword) {

        if (user == null) {
            throw new IllegalArgumentException("User not found.");
        }
        if (newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException("Password is required.");
        }

        String oldPassword = user.getPassword();
        user.setPassword(newPassword);
        try {
            FileHandler.save("users", users);
        } catch (StorageException e) {
            user.setPassword(oldPassword);
            throw e;
        }
    }

    @Override
    public void deactivateUser(User currentUser, User user) {

        if (user == null) {
            throw new IllegalArgumentException("User not found.");
        }
        if (user.getRole() == Role.ADMIN) {
            throw new IllegalArgumentException("The admin account cannot be deactivated because it is the only admin.");
        }
        if (user.getId().equals(currentUser.getId())) {
            throw new IllegalArgumentException("You cannot deactivate your own account.");
        }

        boolean wasActive = user.isActive();
        if(!wasActive){
            throw new IllegalArgumentException("Account is already deactivated.");
        }
        user.setActive(false);
        try {
            FileHandler.save("users", users);
        } catch (StorageException e) {
            user.setActive(wasActive);
            throw e;
        }
    }

    @Override
    public ArrayList<User> getAllUsers(User currentUser) {

        return new ArrayList<User>(users);
    }

    // used by login, so no admin check; returns null if there is no such user
    @Override
    public User findByUsername(String username) {
        for (User u : users) {
            if (u.getUsername().equals(username)) {
                return u;
            }
        }
        return null;
    }
    @Override
    public void activateUser(User currentUser, User user) {

        if (user == null) {
            throw new IllegalArgumentException("User not found.");
        }
        if (user.isActive()) {
            throw new IllegalArgumentException("Account is already active.");
        }

        user.setActive(true);
        try {
            FileHandler.save("users", users);
        } catch (StorageException e) {
            user.setActive(false);              // undo
            throw e;
        }
    }
}