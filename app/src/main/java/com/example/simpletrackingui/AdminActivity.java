package com.example.simpletrackingui;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class AdminActivity extends AppCompatActivity {

    private RecyclerView userRecyclerView;
    private Button adminLogoutBtn;
    private DatabaseHelper dbHelper;
    private UserAdapter adapter;
    private List<User> userList = new ArrayList<>();
    private DatabaseReference usersRef;
    private ValueEventListener usersListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_admin);

        userRecyclerView = findViewById(R.id.adminUserRecyclerView);
        adminLogoutBtn = findViewById(R.id.adminLogoutBtn);
        dbHelper = new DatabaseHelper(this);

        userRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new UserAdapter(userList);
        userRecyclerView.setAdapter(adapter);

        // START SYNC
        setupRealtimeSync();

        adminLogoutBtn.setOnClickListener(v -> {
            startActivity(new Intent(AdminActivity.this, MainActivity.class));
            finish();
        });
    }

    private void setupRealtimeSync() {
        usersRef = FirebaseDatabase.getInstance().getReference("users");
        usersListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                userList.clear(); // Clear old list for UI
                SQLiteDatabase db = dbHelper.getWritableDatabase();
                
                if (!snapshot.exists()) {
                    Log.d("ADMIN_SYNC", "No users found in Firebase.");
                }

                for (DataSnapshot ds : snapshot.getChildren()) {
                    String email = ds.child("email").getValue(String.class);
                    String name = ds.child("name").getValue(String.class);
                    String status = ds.child("status").getValue(String.class);
                    String base64Image = ds.child("profileImage").getValue(String.class);
                    
                    if (email != null && !"deleted".equals(status)) {
                        String lowerEmail = email.toLowerCase().trim();
                        String displayName = (name != null && !name.isEmpty()) ? name : "User";
                        
                        if (!"admin@gmail.com".equalsIgnoreCase(lowerEmail)) {
                            User user = new User(0, displayName, lowerEmail);
                            user.setProfileImage(base64Image); // Assuming User class has this or just use for sync
                            userList.add(user);
                        }

                        // Background Sync to Local DB
                        int localId = dbHelper.getUserIdByEmail(lowerEmail);
                        byte[] imageBytes = null;
                        if (base64Image != null && !base64Image.isEmpty()) {
                            try {
                                imageBytes = Base64.decode(base64Image, Base64.DEFAULT);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }

                        if (localId == -1) {
                            // Add new user from Firebase to Local DB
                            dbHelper.addUser(displayName, lowerEmail, "", "", "12345678");
                            if (imageBytes != null) {
                                int newId = dbHelper.getUserIdByEmail(lowerEmail);
                                dbHelper.updateUserImage(newId, imageBytes);
                            }
                        } else {
                            // Update existing user info and image in Local DB
                            ContentValues cv = new ContentValues();
                            cv.put("name", displayName);
                            if (imageBytes != null) {
                                cv.put("image", imageBytes);
                            }
                            db.update("users", cv, "id=?", new String[]{String.valueOf(localId)});
                        }
                    }
                }
                adapter.notifyDataSetChanged(); 
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AdminActivity.this, "Sync failed: " + error.getMessage(), Toast.LENGTH_LONG).show();
                Log.e("ADMIN_SYNC", "Error: " + error.getMessage());
            }
        };
        usersRef.addValueEventListener(usersListener);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (usersRef != null && usersListener != null) {
            usersRef.removeEventListener(usersListener);
        }
    }

    private class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {
        private List<User> users;
        public UserAdapter(List<User> users) { this.users = users; }

        @NonNull
        @Override
        public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.user_item, parent, false);
            return new UserViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
            User user = users.get(position);
            holder.userName.setText(user.getName());
            holder.userEmail.setText(user.getEmail());
            
            // Display synced profile image in the admin list
            String base64Image = user.getProfileImage();
            if (base64Image != null && !base64Image.isEmpty()) {
                try {
                    byte[] imageBytes = Base64.decode(base64Image, Base64.DEFAULT);
                    Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
                    holder.userProfileImage.setImageBitmap(bitmap);
                } catch (Exception e) {
                    holder.userProfileImage.setImageResource(android.R.drawable.ic_menu_report_image);
                }
            } else {
                holder.userProfileImage.setImageResource(android.R.drawable.ic_menu_report_image);
            }
        }

        @Override
        public int getItemCount() { return users.size(); }

        class UserViewHolder extends RecyclerView.ViewHolder {
            TextView userName, userEmail;
            ImageView userProfileImage;
            public UserViewHolder(@NonNull View itemView) {
                super(itemView);
                userName = itemView.findViewById(R.id.userName);
                userEmail = itemView.findViewById(R.id.userEmail);
                userProfileImage = itemView.findViewById(R.id.userProfileImage); // Ensure this ID exists in user_item.xml
            }
        }
    }
}
