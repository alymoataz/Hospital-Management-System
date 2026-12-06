package careflow.service;

import careflow.model.Role;
import careflow.model.User;

import java.util.ArrayList;

public interface UserService {
    User addUser(User currentUser, String username, String password, Role role);
    void changePassword(User currentUser, User user, String newPassword);
    void deactivateUser(User currentUser, User user);
    void activateUser(User currentUser, User user);
    ArrayList<User> getAllUsers(User currentUser);
    User findByUsername(String username);
}