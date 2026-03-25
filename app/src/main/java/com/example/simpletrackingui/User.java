package com.example.simpletrackingui;

public class User {
    private int id; // SQLite ID
    private String name;
    private String email;
    private String firebaseUid; 
    private String profileImage; // Base64 string

    // REQUIRED FOR FIREBASE: Empty constructor
    public User() {
    }

    public User(int id, String name, String email, String firebaseUid) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.firebaseUid = firebaseUid;
    }

    public User(int id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.firebaseUid = null;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getFirebaseUid() { return firebaseUid; }
    public String getProfileImage() { return profileImage; }
    
    public void setId(int id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setEmail(String email) { this.email = email; }
    public void setFirebaseUid(String firebaseUid) { this.firebaseUid = firebaseUid; }
    public void setProfileImage(String profileImage) { this.profileImage = profileImage; }
}
