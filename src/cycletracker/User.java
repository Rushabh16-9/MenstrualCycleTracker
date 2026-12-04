package cycletracker;

public class User {
    private final int id;
    private final String username;
    private final String fullName;
    private final String passwordHash;

    public User(int id, String username, String fullName, String passwordHash) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
}
