package careflow.model;

import java.io.Serializable;

public class User implements Identifiable, Serializable {

    private String id;
    private String username;
    private String password;
    private Role role;
    private boolean active = true;

    public User( String username, String password, Role role) {
        if(!isValidString(username)||!isValidString(password))
            throw new IllegalArgumentException("Invalid username or password");
        this.username = username;
        this.password = password;
        if(role==null)
            throw new IllegalArgumentException("Role cant be null");
        this.role = role;
    }

    public boolean isValidString(String s){
        return !(s==null || s.isBlank());
    }
    @Override public String getId() { return id; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public Role getRole() { return role; }
    public boolean isActive() { return active; }

    public void setUsername(String username) { this.username = username; }
    public void setPassword(String password) { this.password = password; }
    public void setRole(Role role) { this.role = role; }
    public void setActive(boolean active) { this.active = active; }
    @Override public void setId(String id) {
        if (this.id != null) throw new IllegalStateException("ID is already set.");
        this.id = id;
    }
}