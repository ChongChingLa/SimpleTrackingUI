package com.example.simpletrackingui;

public class Expense {
    private String name;
    private double amount;
    private double paid_amount;
    private String status;
    private String type;
    private String dueDate;
    private String firebaseKey;

    public Expense() {
        // Required for Firebase
    }

    public Expense(String name, double amount, double paid_amount, String status, String type, String dueDate, String firebaseKey) {
        this.name = name;
        this.amount = amount;
        this.paid_amount = paid_amount;
        this.status = status;
        this.type = type;
        this.dueDate = dueDate;
        this.firebaseKey = firebaseKey;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public double getPaid_amount() {
        return paid_amount;
    }

    public void setPaid_amount(double paid_amount) {
        this.paid_amount = paid_amount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDueDate() {
        return dueDate;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public String getFirebaseKey() {
        return firebaseKey;
    }

    public void setFirebaseKey(String firebaseKey) {
        this.firebaseKey = firebaseKey;
    }
}
