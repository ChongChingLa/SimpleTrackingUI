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

public class AddCreditActivity extends AppCompatActivity {

    private EditText etBorrowerName, etCreditAmount, etCreditDueDate;
    private Spinner spinnerCreditStatus;
    private Button saveCreditBtn, cancelCreditBtn;

    private static final String DATABASE_URL = "https://simpletrackingui-default-rtdb.firebaseio.com/";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_credit);

        etBorrowerName = findViewById(R.id.etBorrowerName);
        etCreditAmount = findViewById(R.id.etCreditAmount);
        etCreditDueDate = findViewById(R.id.etCreditDueDate);
        spinnerCreditStatus = findViewById(R.id.spinnerCreditStatus);
        saveCreditBtn = findViewById(R.id.saveCreditBtn);
        cancelCreditBtn = findViewById(R.id.cancelCreditBtn);

        etCreditDueDate.setOnClickListener(v -> showDatePicker());

        saveCreditBtn.setOnClickListener(v -> {
            String name = etBorrowerName.getText().toString().trim();
            String amountStr = etCreditAmount.getText().toString().trim();
            String dueDate = etCreditDueDate.getText().toString().trim();
            String status = spinnerCreditStatus.getSelectedItem().toString();
            String type = "Credit";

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

        cancelCreditBtn.setOnClickListener(v -> finish());
    }

    private void saveToFirebase(String name, double amount, String type, String dueDate, String status) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        // Path corrected to users/uid/transactions to fix permission error
        DatabaseReference ref = FirebaseDatabase.getInstance(DATABASE_URL).getReference("users").child(uid).child("transactions");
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
                Toast.makeText(this, "Credit Saved", Toast.LENGTH_SHORT).show();
                finish();
            })
            .addOnFailureListener(e -> Toast.makeText(this, "Firebase Error: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void showDatePicker() {
        final Calendar c = Calendar.getInstance();
        DatePickerDialog dpd = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            etCreditDueDate.setText(dayOfMonth + "/" + (month + 1) + "/" + year);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        dpd.show();
    }
}
