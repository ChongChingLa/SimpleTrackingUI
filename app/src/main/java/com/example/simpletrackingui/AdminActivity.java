package com.example.simpletrackingui;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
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

        // 1. Load what we have locally first
        loadUsersFromLocal();

        // 2. Start Real-time Sync from Firebase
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
                SQLiteDatabase db = dbHelper.getWritableDatabase();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    String email = ds.child("email").getValue(String.class);
                    String name = ds.child("name").getValue(String.class);
                    String status = ds.child("status").getValue(String.class);
                    
                    if (email != null && !"deleted".equals(status)) {
                        String lowerEmail = email.toLowerCase().trim();
                        String displayName = (name != null && !name.isEmpty()) ? name : "User";
                        
                        // Sync with local database
                        int localId = dbHelper.getUserIdByEmail(lowerEmail);
                        if (localId == -1) {
                            dbHelper.addUser(displayName, lowerEmail, "", "", "12345678");
                        } else {
                            ContentValues cv = new ContentValues();
                            cv.put("name", displayName);
                            db.update("users", cv, "id=?", new String[]{String.valueOf(localId)});
                        }
                    }
                }
                // Refresh the UI list
                loadUsersFromLocal();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(AdminActivity.this, "Sync failed: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };
        usersRef.addValueEventListener(usersListener);
    }

    private void loadUsersFromLocal() {
        userList.clear();
        Cursor cursor = dbHelper.getAllUsers();
        if (cursor != null && cursor.moveToFirst()) {
            do {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow("id"));
                String name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
                String email = cursor.getString(cursor.getColumnIndexOrThrow("email"));
                if (!"admin@gmail.com".equalsIgnoreCase(email)) {
                    userList.add(new User(id, name, email));
                }
            } while (cursor.moveToNext());
            cursor.close();
        }
        adapter.notifyDataSetChanged();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Remove listener to save battery/data when activity is closed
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
        }

        @Override
        public int getItemCount() { return users.size(); }

        class UserViewHolder extends RecyclerView.ViewHolder {
            TextView userName, userEmail;
            public UserViewHolder(@NonNull View itemView) {
                super(itemView);
                userName = itemView.findViewById(R.id.userName);
                userEmail = itemView.findViewById(R.id.userEmail);
            }
        }
    }
}
