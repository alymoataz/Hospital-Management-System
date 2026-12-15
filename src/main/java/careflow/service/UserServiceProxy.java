package careflow.service;

import careflow.model.Role;
import careflow.model.User;
import careflow.util.UnauthorizedException;

import java.util.ArrayList;

public class UserServiceProxy implements UserService {
    private UserService real; //expecting userServiceImpl object

    public UserServiceProxy(UserService real) {
        this.real = real;
    }

    private void requireAdmin(User currentUser, String action) {
        if (currentUser == null || currentUser.getRole() != Role.ADMIN) {
            throw new UnauthorizedException("Only an admin can " + action + ".");
        }
    }

    @Override
    public User addUser(User currentUser, String username, String password, Role role) {
        requireAdmin(currentUser, "add users");
        return real.addUser(currentUser, username, password, role);
    }

    @Override
    public void changePassword(User currentUser, User user, String newPassword) {
        requireAdmin(currentUser, "change passwords");
        real.changePassword(currentUser, user, newPassword);
    }

    @Override
    public void deactivateUser(User currentUser, User user) {
        requireAdmin(currentUser, "deactivate users");
        real.deactivateUser(currentUser, user);
    }

    @Override
    public void activateUser(User currentUser, User user) {
        requireAdmin(currentUser, "activate users");
        real.activateUser(currentUser, user);
    }

    @Override
    public ArrayList<User> getAllUsers(User currentUser) {
        requireAdmin(currentUser, "view users");
        return real.getAllUsers(currentUser);
    }

    @Override
    public User findByUsername(String username) {
        return real.findByUsername(username);       // no check, login needs it before anyone is logged in
    }
}