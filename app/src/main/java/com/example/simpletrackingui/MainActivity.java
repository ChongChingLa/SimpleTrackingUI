package com.example.simpletrackingui;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.simpletrackingui.databinding.ActivityMainBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.concurrent.Executor;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private FirebaseAuth mAuth;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        db = new DatabaseHelper(this);

        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        boolean biometricEnabled = sharedPreferences.getBoolean("biometricEnabled", false);
        int savedUserId = sharedPreferences.getInt("userId", -1);

        // FIX: Add a slight delay to the Biometric prompt to ensure the UI has finished drawing.
        // This prevents the common "Black Screen" crash on some devices.
        if (biometricEnabled && savedUserId != -1 && mAuth.getCurrentUser() != null) {
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                showBiometricPrompt(sharedPreferences);
            }, 500);
        }

        binding.loginBtn.setOnClickListener(v -> {
            String email = binding.loginEmail.getText().toString().trim().toLowerCase();
            String password = binding.loginPassword.getText().toString().trim();

            if(email.isEmpty() || password.isEmpty()){
                Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            } else {
                if (email.equals("admin@gmail.com") && password.equals("12345678")) {
                    startActivity(new Intent(MainActivity.this, AdminActivity.class));
                    finish();
                    return;
                }

                mAuth.signInWithEmailAndPassword(email, password)
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            String uid = mAuth.getCurrentUser().getUid();
                            verifyUserAccess(uid, email, sharedPreferences);
                        } else {
                            Toast.makeText(this, "Login Failed: " + (task.getException() != null ? task.getException().getMessage() : "Unknown Error"), Toast.LENGTH_SHORT).show();
                        }
                    });
            }
        });

        binding.signupLink.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, SignupActivity.class));
        });

        binding.forgotPassword.setOnClickListener(v -> {
            startActivity(new Intent(MainActivity.this, ForgotPasswordActivity.class));
        });
    }

    private void verifyUserAccess(String uid, String email, SharedPreferences sharedPreferences) {
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("users").child(uid);
        ref.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String status = snapshot.child("status").getValue(String.class);
                    if ("deleted".equals(status)) {
                        mAuth.signOut();
                        Toast.makeText(MainActivity.this, "This account has been disabled.", Toast.LENGTH_LONG).show();
                        return;
                    }

                    int userId = db.getUserIdByEmail(email);
                    if (userId == -1) {
                        db.addUser("User", email, "", "", "12345678"); 
                        userId = db.getUserIdByEmail(email);
                    }
                    
                    if (userId != -1) {
                        // SYNC PROFILE IMAGE FROM CLOUD
                        String base64Image = snapshot.child("profileImage").getValue(String.class);
                        if (base64Image != null && !base64Image.isEmpty()) {
                            try {
                                byte[] imageBytes = Base64.decode(base64Image, Base64.DEFAULT);
                                db.updateUserImage(userId, imageBytes);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }

                        SharedPreferences.Editor editor = sharedPreferences.edit();
                        editor.putInt("userId", userId);
                        editor.putString("userEmail", email);
                        editor.apply();

                        Toast.makeText(MainActivity.this, "Login Successful", Toast.LENGTH_SHORT).show();
                        startActivity(new Intent(MainActivity.this, DashboardActivity.class));
                        finish();
                    }
                } else {
                    mAuth.signOut();
                    Toast.makeText(MainActivity.this, "This account no longer exists.", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(MainActivity.this, "Authentication failed: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showBiometricPrompt(SharedPreferences sharedPreferences) {
        if (isFinishing() || isDestroyed()) return; // SAFETY CHECK

        Executor executor = ContextCompat.getMainExecutor(this);
        BiometricPrompt biometricPrompt = new BiometricPrompt(MainActivity.this,
                executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                String uid = (mAuth.getCurrentUser() != null) ? mAuth.getCurrentUser().getUid() : null;
                String email = sharedPreferences.getString("userEmail", "");
                if (uid != null) {
                    verifyUserAccess(uid, email, sharedPreferences);
                }
            }

            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
            }

            @Override
            public void onAuthenticationFailed() {
                super.onAuthenticationFailed();
            }
        });

        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Biometric Login")
                .setSubtitle("Log in using your biometric credential")
                .setNegativeButtonText("Use account password")
                .build();

        biometricPrompt.authenticate(promptInfo);
    }
}
