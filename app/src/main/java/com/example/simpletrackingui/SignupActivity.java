package com.example.simpletrackingui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class SignupActivity extends AppCompatActivity {

    EditText fullName, emailSignup, passwordSignup, confirmPassword;
    Button signupBtn;
    TextView loginLink;
    FirebaseAuth mAuth;
    DatabaseHelper localDb;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_signup);

        fullName = findViewById(R.id.fullName);
        emailSignup = findViewById(R.id.emailSignup);
        passwordSignup = findViewById(R.id.passwordSignup);
        confirmPassword = findViewById(R.id.confirmPassword);
        signupBtn = findViewById(R.id.signupBtn);
        loginLink = findViewById(R.id.loginLink);

        mAuth = FirebaseAuth.getInstance();
        localDb = new DatabaseHelper(this);

        signupBtn.setOnClickListener(v -> {
            String name = fullName.getText().toString().trim();
            // Force email to lowercase
            String email = emailSignup.getText().toString().trim().toLowerCase();
            String pass = passwordSignup.getText().toString();
            String confirm = confirmPassword.getText().toString();

            if(name.isEmpty() || email.isEmpty() || pass.isEmpty() || confirm.isEmpty()){
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            } else if (pass.length() < 8) {
                Toast.makeText(this, "Password must be at least 8 characters", Toast.LENGTH_SHORT).show();
            } else if(!pass.equals(confirm)){
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
            } else {
                mAuth.createUserWithEmailAndPassword(email, pass)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            String userId = mAuth.getCurrentUser().getUid();
                            saveUserToFirebase(userId, name, email);
                            localDb.addUser(name, email, "", "", pass);
                            Toast.makeText(this, "Account Created Successfully", Toast.LENGTH_SHORT).show();
                            startActivity(new Intent(SignupActivity.this, MainActivity.class));
                            finish();
                        } else {
                            Toast.makeText(this, "Signup Failed: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
            }
        });

        loginLink.setOnClickListener(v -> {
            startActivity(new Intent(SignupActivity.this, MainActivity.class));
            finish();
        });
    }

    private void saveUserToFirebase(String userId, String name, String email) {
        DatabaseReference mDatabase = FirebaseDatabase.getInstance().getReference();
        Map<String, Object> user = new HashMap<>();
        user.put("name", name);
        user.put("email", email.toLowerCase().trim()); // Double check lowercase
        user.put("status", "active");
        user.put("createdAt", System.currentTimeMillis());
        mDatabase.child("users").child(userId).setValue(user);
    }
}
