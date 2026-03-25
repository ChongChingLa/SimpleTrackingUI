package com.example.simpletrackingui;

import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class AddPaymentActivity extends AppCompatActivity {

    private EditText etName, etAmount, etDueDate;
    private Spinner spinnerStatus;
    private Button saveBtn, cancelBtn;
    private DatabaseHelper dbHelper;
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_payment);

        etName = findViewById(R.id.etName);
        etAmount = findViewById(R.id.etAmount);
        etDueDate = findViewById(R.id.etDueDate);
        spinnerStatus = findViewById(R.id.spinnerStatus);
        saveBtn = findViewById(R.id.saveBtn);
        cancelBtn = findViewById(R.id.cancelBtn);

        dbHelper = new DatabaseHelper(this);
        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        userId = sharedPreferences.getInt("userId", -1);

        etDueDate.setOnClickListener(v -> showDatePicker());

        saveBtn.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String amountStr = etAmount.getText().toString().trim();
            String dueDate = etDueDate.getText().toString().trim();
            String status = spinnerStatus.getSelectedItem().toString();
            String type = "Expense";

            if (name.isEmpty() || amountStr.isEmpty() || dueDate.isEmpty()) {
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }

            try {
                double amount = Double.parseDouble(amountStr);
                // Save to BOTH Local DB and Firebase
                saveData(name, amount, type, dueDate, status);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
            }
        });

        cancelBtn.setOnClickListener(v -> finish());
    }

    private void saveData(String name, double amount, String type, String dueDate, String status) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        // 1. Generate Firebase Key first
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("users").child(uid).child("transactions");
        String key = ref.push().getKey();

        if (key == null) return;

        // 2. Save to LOCAL SQLite Database (So it shows up instantly)
        boolean isLocalSaved = dbHelper.addPaymentWithFullDetails(name, amount, 0.0, type, dueDate, status, userId, key);

        if (isLocalSaved) {
            // 3. Save to FIREBASE Cloud
            Map<String, Object> transaction = new HashMap<>();
            transaction.put("name", name);
            transaction.put("amount", amount);
            transaction.put("paid_amount", 0.0);
            transaction.put("type", type);
            transaction.put("dueDate", dueDate);
            transaction.put("status", status);
            transaction.put("timestamp", System.currentTimeMillis());

            ref.child(key).setValue(transaction)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Expense Saved Successfully", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> {
                    // Even if Firebase fails, it's saved locally!
                    Toast.makeText(this, "Saved Locally (Syncing to Cloud later)", Toast.LENGTH_SHORT).show();
                    finish();
                });
        } else {
            Toast.makeText(this, "Failed to save record", Toast.LENGTH_SHORT).show();
        }
    }

    private void showDatePicker() {
        final Calendar c = Calendar.getInstance();
        DatePickerDialog dpd = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            etDueDate.setText(dayOfMonth + "/" + (month + 1) + "/" + year);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        dpd.show();
    }
}
