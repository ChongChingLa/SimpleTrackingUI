package com.example.simpletrackingui;

import android.app.AlertDialog;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PaymentAdapter extends RecyclerView.Adapter<PaymentAdapter.PaymentViewHolder> {

    private final List<Payment> paymentList;
    private final DatabaseHelper db;
    private OnPaymentProcessedListener listener;

    public interface OnPaymentProcessedListener {
        void onPaymentProcessed();
    }

    public void setOnPaymentProcessedListener(OnPaymentProcessedListener listener) {
        this.listener = listener;
    }

    public PaymentAdapter(List<Payment> paymentList, DatabaseHelper db) {
        this.paymentList = paymentList;
        this.db = db;
    }

    @NonNull
    @Override
    public PaymentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.payment_item, parent, false);
        return new PaymentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PaymentViewHolder holder, int position) {
        Payment payment = paymentList.get(position);

        holder.dueDate.setText(payment.getDuedate());
        holder.description.setText(payment.getName());
        holder.category.setText(payment.getType());
        holder.amount.setText(String.format("%.2f", payment.getAmount()));
        holder.status.setText(payment.getStatus());

        updateStatusUI(holder.status, payment.getStatus());

        if (payment.getType().equalsIgnoreCase("Credit")) {
            holder.addCreditBtn.setVisibility(View.VISIBLE);
        } else {
            holder.addCreditBtn.setVisibility(View.GONE);
        }

        if (payment.getStatus().equalsIgnoreCase("Paid")) {
            holder.payBtn.setVisibility(View.GONE);
        } else {
            holder.payBtn.setVisibility(View.VISIBLE);
        }

        holder.payBtn.setOnClickListener(v -> showPaymentDialog(v, payment, position));
        holder.addCreditBtn.setOnClickListener(v -> showAddCreditDialog(v, payment, position));
        holder.deleteBtn.setOnClickListener(v -> showDeleteDialog(v, payment, position));
    }

    private void showDeleteDialog(View v, Payment payment, int position) {
        new AlertDialog.Builder(v.getContext())
                .setTitle("Delete Record")
                .setMessage("Are you sure?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    boolean deleted = db.deletePayment(payment.getId());
                    if (deleted) {
                        deleteFromFirebase(payment);
                        paymentList.remove(position);
                        notifyItemRemoved(position);
                        if (listener != null) listener.onPaymentProcessed();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteFromFirebase(Payment payment) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid != null && payment.getFirebaseKey() != null) {
            // Path fixed to match DashboardActivity
            FirebaseDatabase.getInstance().getReference("users").child(uid).child("transactions")
                .child(payment.getFirebaseKey()).removeValue();
        }
    }

    private void showPaymentDialog(View v, Payment payment, int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(v.getContext());
        builder.setTitle("Pay: " + payment.getName());

        LinearLayout layout = new LinearLayout(v.getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 20, 50, 10);

        final TextView tvCurrent = new TextView(v.getContext());
        tvCurrent.setText("Remaining Balance: ₱ " + String.format("%.2f", payment.getAmount()));
        layout.addView(tvCurrent);

        final EditText etAmount = new EditText(v.getContext());
        etAmount.setHint("Enter amount to pay");
        etAmount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layout.addView(etAmount);

        builder.setView(layout);

        builder.setPositiveButton("Pay", (dialog, which) -> {
            String input = etAmount.getText().toString().trim();
            if (input.isEmpty()) return;

            try {
                double paidNow = Double.parseDouble(input);
                
                if (paidNow <= 0) {
                    Toast.makeText(v.getContext(), "Enter a valid amount", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (paidNow > payment.getAmount() + 0.01) {
                    Toast.makeText(v.getContext(), "Payment exceeds remaining balance", Toast.LENGTH_LONG).show();
                    return;
                }

                if (db.deductCreditAmount(payment.getId(), paidNow)) {
                    double newBalance = Math.max(0, payment.getAmount() - paidNow);
                    double newTotalPaid = payment.getPaidAmount() + paidNow;
                    String newStatus = newBalance <= 0.01 ? "Paid" : "Pending";

                    payment.setAmount(newBalance);
                    payment.setPaidAmount(newTotalPaid);
                    payment.setStatus(newStatus);
                    
                    updateFirebaseTransaction(payment);

                    notifyItemChanged(position);
                    if (listener != null) listener.onPaymentProcessed();
                    Toast.makeText(v.getContext(), "Payment recorded", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(v.getContext(), "Invalid amount", Toast.LENGTH_SHORT).show();
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void updateFirebaseTransaction(Payment payment) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null || payment.getFirebaseKey() == null) return;

        // Path fixed to match DashboardActivity: users/{uid}/transactions
        DatabaseReference ref = FirebaseDatabase.getInstance().getReference("users")
                .child(uid).child("transactions").child(payment.getFirebaseKey());

        Map<String, Object> updates = new HashMap<>();
        updates.put("amount", payment.getAmount());
        updates.put("paid_amount", payment.getPaidAmount());
        updates.put("status", payment.getStatus());

        ref.updateChildren(updates);
    }

    private void showAddCreditDialog(View v, Payment payment, int position) {
        AlertDialog.Builder builder = new AlertDialog.Builder(v.getContext());
        builder.setTitle("Add Credit");
        final EditText etAmount = new EditText(v.getContext());
        etAmount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        builder.setView(etAmount);

        builder.setPositiveButton("Add", (dialog, which) -> {
            try {
                double addAmount = Double.parseDouble(etAmount.getText().toString());
                if (db.addCreditAmount(payment.getId(), addAmount)) {
                    payment.setAmount(payment.getAmount() + addAmount);
                    if (payment.getAmount() > 0 && payment.getStatus().equalsIgnoreCase("Paid")) {
                        payment.setStatus("Pending");
                    }
                    
                    updateFirebaseTransaction(payment);
                    notifyItemChanged(position);
                    if (listener != null) listener.onPaymentProcessed();
                }
            } catch (Exception e) {}
        });
        builder.show();
    }

    private void updateStatusUI(TextView statusView, String status) {
        switch (status.toLowerCase()) {
            case "paid": statusView.setTextColor(Color.GREEN); break;
            case "pending": statusView.setTextColor(Color.YELLOW); break;
            case "overdue": statusView.setTextColor(Color.RED); break;
            default: statusView.setTextColor(Color.WHITE);
        }
    }

    @Override
    public int getItemCount() { return paymentList.size(); }

    static class PaymentViewHolder extends RecyclerView.ViewHolder {
        TextView dueDate, description, category, amount, status;
        Button payBtn, addCreditBtn, deleteBtn;
        public PaymentViewHolder(@NonNull View itemView) {
            super(itemView);
            dueDate = itemView.findViewById(R.id.dueDate);
            description = itemView.findViewById(R.id.description);
            category = itemView.findViewById(R.id.category);
            amount = itemView.findViewById(R.id.amount);
            status = itemView.findViewById(R.id.status);
            payBtn = itemView.findViewById(R.id.payBtn);
            addCreditBtn = itemView.findViewById(R.id.addCreditBtn);
            deleteBtn = itemView.findViewById(R.id.deleteBtn);
        }
    }
}
