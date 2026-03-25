package com.example.simpletrackingui;

import android.app.DatePickerDialog;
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
                saveToFirebase(name, amount, type, dueDate, status);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
            }
        });

        cancelBtn.setOnClickListener(v -> finish());
    }

    private void saveToFirebase(String name, double amount, String type, String dueDate, String status) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("users").child(uid).child("transactions");
        String key = ref.push().getKey();

        if (key == null) return;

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
                Toast.makeText(this, "Expense Saved", Toast.LENGTH_SHORT).show();
                finish();
            })
            .addOnFailureListener(e -> Toast.makeText(this, "Firebase Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void showDatePicker() {
        final Calendar c = Calendar.getInstance();
        DatePickerDialog dpd = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            etDueDate.setText(dayOfMonth + "/" + (month + 1) + "/" + year);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        dpd.show();
    }
}
