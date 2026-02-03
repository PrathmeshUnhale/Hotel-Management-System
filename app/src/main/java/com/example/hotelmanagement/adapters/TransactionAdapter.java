package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.BillModel;
import com.example.hotelmanagement.utils.CurrencyUtils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {

    private List<BillModel> transactions;
    private Context context;
    private SimpleDateFormat dateFormat;
    private OnBillClickListener listener;

    public interface OnBillClickListener {
        void onBillClick(BillModel bill);
    }

    public TransactionAdapter(Context context, List<BillModel> transactions) {
        this.context = context;
        this.transactions = transactions;
        this.dateFormat = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
    }

    public TransactionAdapter(Context context, List<BillModel> transactions, OnBillClickListener listener) {
        this(context, transactions);
        this.listener = listener;
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_transaction, parent, false);
        return new TransactionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        try {
            BillModel transaction = transactions.get(position);
            if (transaction == null) {
                Log.e("TransactionAdapter", "Transaction at position " + position + " is null");
                // Set placeholder values
                holder.tvBillId.setText("Unknown");
                holder.tvDate.setText("N/A");
                holder.tvAmount.setText("₹0.00");
                holder.tvLocation.setText("N/A");
                holder.tvPaymentMethod.setText("N/A");
                return;
            }
            
            // Format the date
            String dateText = "N/A";
            if (transaction.getBillTime() != null) {
                try {
                    dateText = dateFormat.format(transaction.getBillTime().toDate());
                } catch (Exception e) {
                    Log.e("TransactionAdapter", "Error formatting date: " + e.getMessage());
                }
            } else if (transaction.getTimestamp() > 0) {
                dateText = dateFormat.format(new Date(transaction.getTimestamp()));
            }
            
            // Set transaction details
            String billPrefix = transaction.isRoomBill() ? "R-" : "F-"; // Add prefix to bill ID
            holder.tvBillId.setText(billPrefix + (transaction.getBillId() != null ? transaction.getBillId() : "Unknown"));
            holder.tvDate.setText(dateText);
            
            // Handle amount safely
            double amount = 0;
            try {
                amount = transaction.getTotalAmount();
            } catch (Exception e) {
                Log.e("TransactionAdapter", "Error getting amount: " + e.getMessage());
            }
            holder.tvAmount.setText(CurrencyUtils.formatToRupees(amount));
            
            // Set location with clear identifier
            String location = "N/A";
            if (transaction.isRoomBill()) {
                // It's a room bill
                location = "Room: " + (transaction.getRoomNumber() != null ? transaction.getRoomNumber() : "N/A");
                // Set background color for room bills
                holder.cardTransaction.setCardBackgroundColor(context.getResources().getColor(R.color.room_bill_background));
                // Set a tag so we know it's a room bill
                holder.cardTransaction.setTag("ROOM");
            } else {
                // It's a food bill
                location = "Food - Table: " + (transaction.getTableNumber() != null ? transaction.getTableNumber() : "N/A");
                // Set background color for food bills
                holder.cardTransaction.setCardBackgroundColor(context.getResources().getColor(R.color.food_bill_background));
                // Set a tag so we know it's a food bill
                holder.cardTransaction.setTag("FOOD");
            }
            holder.tvLocation.setText(location);
            
            // Set payment method
            String paymentMethod = transaction.getPaymentMethod();
            holder.tvPaymentMethod.setText(paymentMethod != null ? paymentMethod : "Cash");
            
            // Set click listener
            if (listener != null) {
                holder.cardTransaction.setOnClickListener(v -> listener.onBillClick(transaction));
            }
        } catch (Exception e) {
            Log.e("TransactionAdapter", "Error binding transaction: " + e.getMessage());
            // Set placeholder values
            holder.tvBillId.setText("Error");
            holder.tvDate.setText("N/A");
            holder.tvAmount.setText("₹0.00");
            holder.tvLocation.setText("N/A");
            holder.tvPaymentMethod.setText("N/A");
        }
    }

    @Override
    public int getItemCount() {
        // Safely handle null transactions list
        if (transactions == null) {
            Log.w("TransactionAdapter", "Transactions list is null");
            return 0;
        }
        return transactions.size();
    }
    
    public void updateData(List<BillModel> newTransactions) {
        try {
            // Handle null new transactions list safely
            if (newTransactions == null) {
                Log.w("TransactionAdapter", "Received null transactions list in updateData");
                // Just clear existing data instead of setting to null
                if (this.transactions != null) {
                    this.transactions.clear();
                } else {
                    this.transactions = new ArrayList<>();
                }
            } else {
                this.transactions = newTransactions;
            }
            notifyDataSetChanged();
        } catch (Exception e) {
            Log.e("TransactionAdapter", "Error updating transaction data: " + e.getMessage(), e);
            // Reset to empty list if there's an error
            this.transactions = new ArrayList<>();
            notifyDataSetChanged();
        }
    }

    public static class TransactionViewHolder extends RecyclerView.ViewHolder {
        TextView tvBillId, tvDate, tvAmount, tvLocation, tvPaymentMethod;
        CardView cardTransaction;

        public TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvBillId = itemView.findViewById(R.id.tvBillId);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvPaymentMethod = itemView.findViewById(R.id.tvPaymentMethod);
            cardTransaction = itemView.findViewById(R.id.cardTransaction);
        }
    }
} 