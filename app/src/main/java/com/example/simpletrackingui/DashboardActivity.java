package com.example.simpletrackingui;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DashboardActivity extends AppCompatActivity {

    private PieChart pieChart;
    private TextView totalPaidAmount, paidCount, pendingCount, overdueCount, historyHeader;
    private Button expensesBtn, creditsBtn, addExpenseBtn, historyBtn;
    private ImageView profileBtn;
    private LinearLayout cardPaid, cardPending, cardOverdue;
    private RecyclerView expenseRecyclerView;
    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;
    private DatabaseHelper dbHelper;
    private List<Expense> expenseList;
    private List<Expense> allTransactions;
    private ExpenseAdapter adapter;
    private ValueEventListener securityListener;
    private ValueEventListener profileImageListener;
    
    private String currentTypeFilter = "Expense";
    private String currentStatusFilter = "All";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_dashboard);

        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() == null) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        mDatabase = FirebaseDatabase.getInstance().getReference();
        dbHelper = new DatabaseHelper(this);
        
        setupSecurityListener();

        pieChart = findViewById(R.id.pieChart);
        totalPaidAmount = findViewById(R.id.totalPaidAmount);
        paidCount = findViewById(R.id.paidCount);
        pendingCount = findViewById(R.id.pendingCount);
        overdueCount = findViewById(R.id.overdueCount);
        historyHeader = findViewById(R.id.historyHeader);
        expenseRecyclerView = findViewById(R.id.expenseRecyclerView);
        
        expensesBtn = findViewById(R.id.expensesBtn);
        creditsBtn = findViewById(R.id.creditsBtn);
        addExpenseBtn = findViewById(R.id.addExpenseBtn);
        historyBtn = findViewById(R.id.historyBtn);
        profileBtn = findViewById(R.id.profileBtn);
        
        cardPaid = findViewById(R.id.cardPaid);
        cardPending = findViewById(R.id.cardPending);
        cardOverdue = findViewById(R.id.cardOverdue);

        expenseRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        expenseList = new ArrayList<>();
        allTransactions = new ArrayList<>();

        profileBtn.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        findViewById(R.id.logoutBtn).setOnClickListener(v -> showLogoutConfirmation());

        expensesBtn.setOnClickListener(v -> {
            currentTypeFilter = "Expense";
            currentStatusFilter = "All"; 
            updateFilterUI();
        });

        creditsBtn.setOnClickListener(v -> {
            currentTypeFilter = "Credit";
            currentStatusFilter = "All"; 
            updateFilterUI();
        });

        cardPaid.setOnClickListener(v -> toggleStatusFilter("Paid"));
        cardPending.setOnClickListener(v -> toggleStatusFilter("Pending"));
        cardOverdue.setOnClickListener(v -> toggleStatusFilter("Overdue"));

        addExpenseBtn.setOnClickListener(v -> {
            if ("Expense".equalsIgnoreCase(currentTypeFilter)) {
                startActivity(new Intent(this, AddPaymentActivity.class));
            } else {
                startActivity(new Intent(this, AddCreditActivity.class));
            }
        });

        loadData();
        loadUserProfileImage();
        updateFilterUI();
    }

    private void loadUserProfileImage() {
        int userId = getSharedPreferences("UserPrefs", MODE_PRIVATE).getInt("userId", -1);
        if (userId == -1) return;

        // 1. Load from local DB first for immediate display
        android.database.Cursor cursor = dbHelper.getUserDetails(userId);
        if (cursor != null && cursor.moveToFirst()) {
            byte[] imageBytes = cursor.getBlob(cursor.getColumnIndexOrThrow("image"));
            if (imageBytes != null && imageBytes.length > 0) {
                Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
                profileBtn.setImageBitmap(bitmap);
            }
            cursor.close();
        }

        // 2. Sync from Firebase in real-time
        String uid = mAuth.getUid();
        if (uid != null) {
            if (profileImageListener != null) {
                mDatabase.child("users").child(uid).child("profileImage").removeEventListener(profileImageListener);
            }
            profileImageListener = mDatabase.child("users").child(uid).child("profileImage").addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    String base64Image = snapshot.getValue(String.class);
                    if (base64Image != null && !base64Image.isEmpty()) {
                        try {
                            byte[] imageBytes = Base64.decode(base64Image, Base64.DEFAULT);
                            // Update local DB so it persists
                            dbHelper.updateUserImage(userId, imageBytes);
                            // Update UI
                            Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
                            profileBtn.setImageBitmap(bitmap);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserProfileImage(); 
    }

    private void setupSecurityListener() {
        String uid = mAuth.getUid();
        if (uid == null) return;
        
        securityListener = mDatabase.child("users").child(uid).child("status").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String status = snapshot.getValue(String.class);
                if ("deleted".equals(status)) {
                    mAuth.signOut();
                    Toast.makeText(DashboardActivity.this, "Your account has been disabled by an administrator.", Toast.LENGTH_LONG).show();
                    Intent intent = new Intent(DashboardActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        String uid = mAuth.getUid();
        if (uid != null) {
            if (securityListener != null) {
                mDatabase.child("users").child(uid).child("status").removeEventListener(securityListener);
            }
            if (profileImageListener != null) {
                mDatabase.child("users").child(uid).child("profileImage").removeEventListener(profileImageListener);
            }
        }
    }

    private void showLogoutConfirmation() {
        new AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to logout?")
                .setPositiveButton("Logout", (dialog, which) -> {
                    mAuth.signOut();
                    startActivity(new Intent(DashboardActivity.this, MainActivity.class));
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void toggleStatusFilter(String status) {
        currentStatusFilter = currentStatusFilter.equalsIgnoreCase(status) ? "All" : status;
        updateFilterUI();
    }

    private void updateFilterUI() {
        expensesBtn.setAlpha("Expense".equalsIgnoreCase(currentTypeFilter) ? 1.0f : 0.6f);
        creditsBtn.setAlpha("Credit".equalsIgnoreCase(currentTypeFilter) ? 1.0f : 0.6f);
        
        cardPaid.setAlpha("Paid".equalsIgnoreCase(currentStatusFilter) || "All".equalsIgnoreCase(currentStatusFilter) ? 1.0f : 0.4f);
        cardPending.setAlpha("Pending".equalsIgnoreCase(currentStatusFilter) || "All".equalsIgnoreCase(currentStatusFilter) ? 1.0f : 0.4f);
        cardOverdue.setAlpha("Overdue".equalsIgnoreCase(currentStatusFilter) || "All".equalsIgnoreCase(currentStatusFilter) ? 1.0f : 0.4f);

        if (addExpenseBtn != null) addExpenseBtn.setText("Add " + currentTypeFilter);
        if (historyBtn != null) historyBtn.setVisibility("All".equalsIgnoreCase(currentStatusFilter) ? View.VISIBLE : View.GONE);
        if (historyHeader != null) {
            String statusText = "All".equalsIgnoreCase(currentStatusFilter) ? "" : " (" + currentStatusFilter + ")";
            historyHeader.setText(currentTypeFilter + " Activity" + statusText);
        }
        filterAndDisplay();
    }

    private void loadData() {
        String userId = mAuth.getUid();
        if (userId == null) return;
        mDatabase.child("users").child(userId).child("transactions").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allTransactions.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    Expense expense = ds.getValue(Expense.class);
                    if (expense != null) {
                        expense.setFirebaseKey(ds.getKey());
                        allTransactions.add(expense);
                    }
                }
                filterAndDisplay();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void filterAndDisplay() {
        expenseList.clear();
        double totalTypeCollected = 0;
        int paidCountVal = 0, pendingCountVal = 0, overdueCountVal = 0;
        SimpleDateFormat sdf = new SimpleDateFormat("d/M/yyyy", Locale.getDefault());
        Calendar today = Calendar.getInstance();
        today.set(Calendar.HOUR_OF_DAY, 0); today.set(Calendar.MINUTE, 0); 
        today.set(Calendar.SECOND, 0); today.set(Calendar.MILLISECOND, 0);

        for (Expense e : allTransactions) {
            if (e.getType() != null && e.getType().equalsIgnoreCase(currentTypeFilter)) {
                totalTypeCollected += e.getPaid_amount();
                String status = e.getStatus();
                if ("Deleted".equalsIgnoreCase(status)) continue;
                if (!"Paid".equalsIgnoreCase(status)) {
                    try {
                        if (e.getDueDate() != null && !e.getDueDate().isEmpty()) {
                            Calendar due = Calendar.getInstance();
                            due.setTime(sdf.parse(e.getDueDate()));
                            if (due.before(today)) status = "Overdue";
                        }
                    } catch (Exception ex) {}
                }
                if ("Paid".equalsIgnoreCase(status)) paidCountVal++;
                else if ("Pending".equalsIgnoreCase(status)) pendingCountVal++;
                else if ("Overdue".equalsIgnoreCase(status)) overdueCountVal++;
                if ("All".equalsIgnoreCase(currentStatusFilter) || status.equalsIgnoreCase(currentStatusFilter)) {
                    expenseList.add(e);
                }
            }
        }
        totalPaidAmount.setText(String.format(Locale.getDefault(), "₱ %.2f", totalTypeCollected));
        paidCount.setText(String.valueOf(paidCountVal));
        pendingCount.setText(String.valueOf(pendingCountVal));
        overdueCount.setText(String.valueOf(overdueCountVal));
        updateChart(paidCountVal, pendingCountVal, overdueCountVal);
        if (adapter == null) {
            adapter = new ExpenseAdapter(expenseList);
            expenseRecyclerView.setAdapter(adapter);
        } else {
            adapter.setList(expenseList);
            adapter.notifyDataSetChanged();
        }
    }

    private void updateChart(int paid, int pending, int overdue) {
        ArrayList<PieEntry> entries = new ArrayList<>();
        if (paid > 0) entries.add(new PieEntry(paid, "Paid"));
        if (pending > 0) entries.add(new PieEntry(pending, "Pending"));
        if (overdue > 0) entries.add(new PieEntry(overdue, "Overdue"));
        
        if (entries.isEmpty()) {
            pieChart.clear();
            return;
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        // CLEAN COLORS: Green, Amber, Red
        dataSet.setColors(new int[]{Color.parseColor("#4CAF50"), Color.parseColor("#FFC107"), Color.parseColor("#F44336")});
        dataSet.setValueTextColor(Color.BLACK); // Numbers in black
        dataSet.setValueTextSize(16f); // Larger font for numbers
        dataSet.setSliceSpace(4f); // Cleaner spacing between slices

        PieData data = new PieData(dataSet);
        pieChart.setData(data);
        
        // CLEAN UI TWEAKS
        pieChart.setEntryLabelColor(Color.BLACK); // Labels (Paid, etc) in black
        pieChart.setEntryLabelTextSize(14f); // Larger font for labels
        pieChart.getDescription().setEnabled(false); // Remove "Description Label"
        pieChart.getLegend().setEnabled(false); // Hide the legend for a clean look
        pieChart.setHoleColor(Color.TRANSPARENT);

        pieChart.invalidate();
    }

    private class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.ViewHolder> {
        private List<Expense> list;
        public ExpenseAdapter(List<Expense> list) { this.list = list; }
        public void setList(List<Expense> list) { this.list = list; }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.payment_item, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            Expense e = list.get(position);
            holder.name.setText(e.getName());
            holder.amount.setText(String.format(Locale.getDefault(), "Bal: ₱ %.2f", e.getAmount()));
            holder.status.setText(e.getStatus());
            holder.payBtn.setVisibility("Paid".equalsIgnoreCase(e.getStatus()) ? View.GONE : View.VISIBLE);
            holder.addCreditBtn.setVisibility("Credit".equalsIgnoreCase(e.getType()) ? View.VISIBLE : View.GONE);
            holder.payBtn.setOnClickListener(v -> showPaymentDialog(e));
            holder.addCreditBtn.setOnClickListener(v -> showAddCreditDialog(e));
            holder.deleteBtn.setOnClickListener(v -> deleteTransaction(e));
        }

        private void showPaymentDialog(Expense e) {
            AlertDialog.Builder builder = new AlertDialog.Builder(DashboardActivity.this);
            builder.setTitle("Pay: " + e.getName());
            LinearLayout layout = new LinearLayout(DashboardActivity.this);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(50, 20, 50, 10);
            final TextView tvCurrent = new TextView(DashboardActivity.this);
            tvCurrent.setText("Current Balance: ₱ " + String.format(Locale.getDefault(), "%.2f", e.getAmount()));
            layout.addView(tvCurrent);
            final EditText etAmount = new EditText(DashboardActivity.this);
            etAmount.setHint("Enter amount");
            etAmount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
            layout.addView(etAmount);
            builder.setView(layout);
            builder.setPositiveButton("Pay", (dialog, which) -> {
                try {
                    double payVal = Double.parseDouble(etAmount.getText().toString());
                    if (payVal > 0 && payVal <= e.getAmount() + 0.01) {
                        double newAmt = Math.max(0, e.getAmount() - payVal);
                        double newPaid = e.getPaid_amount() + payVal;
                        String status = newAmt <= 0.01 ? "Paid" : "Pending";
                        updateFirebaseValue(e, newAmt, newPaid, status);
                    }
                } catch (Exception ex) {}
            });
            builder.show();
        }

        private void showAddCreditDialog(Expense e) {
            AlertDialog.Builder builder = new AlertDialog.Builder(DashboardActivity.this);
            builder.setTitle("Add Credit: " + e.getName());
            final EditText etAmount = new EditText(DashboardActivity.this);
            etAmount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
            builder.setView(etAmount);
            builder.setPositiveButton("Add", (dialog, which) -> {
                try {
                    double addVal = Double.parseDouble(etAmount.getText().toString());
                    if (addVal > 0) updateFirebaseValue(e, e.getAmount() + addVal, e.getPaid_amount(), "Pending");
                } catch (Exception ex) {}
            });
            builder.show();
        }

        private void updateFirebaseValue(Expense e, double newAmt, double newPaid, String status) {
            String uid = mAuth.getUid();
            if (uid == null || e.getFirebaseKey() == null) return;
            Map<String, Object> updates = new HashMap<>();
            updates.put("amount", newAmt);
            updates.put("paid_amount", newPaid);
            updates.put("status", status);
            mDatabase.child("users").child(uid).child("transactions").child(e.getFirebaseKey()).updateChildren(updates);
        }

        private void deleteTransaction(Expense e) {
            String uid = mAuth.getUid();
            if (uid == null || e.getFirebaseKey() == null) return;
            new AlertDialog.Builder(DashboardActivity.this).setTitle("Delete").setMessage("Delete this item?").setPositiveButton("Yes", (dialog, id) -> {
                mDatabase.child("users").child(uid).child("transactions").child(e.getFirebaseKey()).child("status").setValue("Deleted");
            }).setNegativeButton("No", null).show();
        }

        @Override public int getItemCount() { return list.size(); }
        class ViewHolder extends RecyclerView.ViewHolder {
            TextView name, amount, status; Button payBtn, deleteBtn, addCreditBtn;
            public ViewHolder(View itemView) {
                super(itemView);
                name = itemView.findViewById(R.id.description); amount = itemView.findViewById(R.id.amount);
                status = itemView.findViewById(R.id.status); payBtn = itemView.findViewById(R.id.payBtn);
                deleteBtn = itemView.findViewById(R.id.deleteBtn); addCreditBtn = itemView.findViewById(R.id.addCreditBtn);
            }
        }
    }
}
