package careflow.service;

import careflow.model.Role;
import careflow.model.User;
import careflow.storage.FileHandler;
import careflow.util.StorageException;
import careflow.util.UnauthorizedException;

import java.util.ArrayList;

public class UserService {
    private ArrayList<User> users;

    public UserService() {
        users = FileHandler.load("users");
    }

    // first run only: one account per role
    public void createDefaultUsers() {
        if (!users.isEmpty()) {
            return;
        }
        ArrayList<User> old = new ArrayList<User>(users);

        User admin = new User("admin", "admin123", Role.ADMIN);
        admin.setId(FileHandler.nextId("ADMIN", users));
        users.add(admin);

        User reception = new User("reception", "reception123", Role.RECEPTIONIST);
        reception.setId(FileHandler.nextId("RECEPTIONIST", users));
        users.add(reception);

        User doctor = new User("doctor", "doctor123", Role.DOCTOR);
        doctor.setId(FileHandler.nextId("DOCTOR", users));
        users.add(doctor);

        User pharmacist = new User("pharmacist", "pharmacist123", Role.PHARMACIST);
        pharmacist.setId(FileHandler.nextId("PHARMACIST", users));
        users.add(pharmacist);

        User accountant = new User("accountant", "accountant123", Role.ACCOUNTANT);
        accountant.setId(FileHandler.nextId("ACCOUNTANT", users));
        users.add(accountant);

        try {
            FileHandler.save("users", users);
        } catch (StorageException e) {
            users = old;
            throw e;
        }
    }

    public User addUser(User currentUser, String username, String password, Role role) {
        if (currentUser == null || currentUser.getRole() != Role.ADMIN) {
            throw new UnauthorizedException("Only an admin can add users.");
        }
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password is required.");
        }
        if (role == null) {
            throw new IllegalArgumentException("Role is required.");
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

    public void changePassword(User currentUser, User user, String newPassword) {
        if (currentUser == null || currentUser.getRole() != Role.ADMIN) {
            throw new UnauthorizedException("Only an admin can change passwords.");
        }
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

    public void deactivateUser(User currentUser, User user) {
        if (currentUser == null || currentUser.getRole() != Role.ADMIN) {
            throw new UnauthorizedException("Only an admin can deactivate users.");
        }
        if (user == null) {
            throw new IllegalArgumentException("User not found.");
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

    public ArrayList<User> getAllUsers(User currentUser) {
        if (currentUser == null || currentUser.getRole() != Role.ADMIN) {
            throw new UnauthorizedException("Only an admin can view users.");
        }
        return new ArrayList<User>(users);
    }

    // used by login, so no admin check; returns null if there is no such user
    public User findByUsername(String username) {
        for (User u : users) {
            if (u.getUsername().equals(username)) {
                return u;
            }
        }
        return null;
    }
    public void activateUser(User currentUser, User user) {
        if (currentUser == null || currentUser.getRole() != Role.ADMIN) {
            throw new UnauthorizedException("Only an admin can activate users.");
        }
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