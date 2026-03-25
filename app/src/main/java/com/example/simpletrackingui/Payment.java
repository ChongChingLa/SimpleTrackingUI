package com.example.simpletrackingui;

public class Payment {
    private int id;
    private String name;
    private double amount;
    private double paidAmount;
    private String type;
    private String duedate;
    private String status;
    private String firebaseKey;

    // REQUIRED FOR FIREBASE
    public Payment() {
    }

    public Payment(int id, String name, double amount, double paidAmount, String type, String duedate, String status, String firebaseKey){
        this.id = id;
        this.name = name;
        this.amount = amount;
        this.paidAmount = paidAmount;
        this.type = type;
        this.duedate = duedate;
        this.status = status;
        this.firebaseKey = firebaseKey;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public double getAmount() { return amount; }
    public double getPaidAmount() { return paidAmount; }
    public String getType() { return type; }
    public String getDuedate() { return duedate; }
    public String getStatus() { return status; }
    public String getFirebaseKey() { return firebaseKey; }

    // Setters are also important for Firebase
    public void setId(int id) { this.id = id; }
    public void setName(String name) { this.name = name; }
    public void setAmount(double amount) { this.amount = amount; }
    public void setPaidAmount(double paidAmount) { this.paidAmount = paidAmount; }
    public void setType(String type) { this.type = type; }
    public void setDuedate(String duedate) { this.duedate = duedate; }
    public void setStatus(String status) { this.status = status; }
    public void setFirebaseKey(String firebaseKey) { this.firebaseKey = firebaseKey; }
}
