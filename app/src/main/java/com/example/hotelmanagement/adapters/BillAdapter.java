package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.BillModel;
import com.example.hotelmanagement.utils.CurrencyUtils;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BillAdapter extends RecyclerView.Adapter<BillAdapter.BillViewHolder> {

    private List<BillModel> bills;
    private List<BillModel> filteredBills;
    private Context context;
    private BillClickListener listener;
    private SimpleDateFormat dateFormat;

    public interface BillClickListener {
        void onViewDetailsClick(BillModel bill);
        void onShareClick(BillModel bill);
        void onPrintClick(BillModel bill);
    }

    public BillAdapter(Context context, List<BillModel> bills, BillClickListener listener) {
        this.context = context;
        this.bills = bills;
        this.filteredBills = new ArrayList<>(bills);
        this.listener = listener;
        this.dateFormat = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
    }

    @NonNull
    @Override
    public BillViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_bill, parent, false);
        return new BillViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BillViewHolder holder, int position) {
        BillModel bill = filteredBills.get(position);
        
        // Format the bill date
        String formattedDate = "N/A";
        if (bill.getBillTime() != null) {
            formattedDate = dateFormat.format(bill.getBillTime().toDate());
        }
        
        // Set bill details
        holder.tvBillId.setText(bill.getBillId());
        holder.tvBillDate.setText(formattedDate);
        holder.tvAmount.setText(CurrencyUtils.formatToRupees(bill.getTotalAmount()));
        
        // Set table or room number
        String location = "N/A";
        if (bill.getTableNumber() != null && !bill.getTableNumber().isEmpty()) {
            location = "Table: " + bill.getTableNumber();
        } else if (bill.getRoomNumber() != null && !bill.getRoomNumber().isEmpty()) {
            location = "Room: " + bill.getRoomNumber();
        }
        holder.tvLocation.setText(location);
        
        // Set payment method
        holder.tvPaymentMethod.setText(bill.getPaymentMethod() != null ? bill.getPaymentMethod() : "N/A");
        
        // Set payment status color
        if (bill.getPaymentStatus() != null && bill.getPaymentStatus().equalsIgnoreCase("COMPLETED")) {
            holder.tvPaymentStatus.setText("PAID");
            holder.tvPaymentStatus.setTextColor(context.getResources().getColor(R.color.colorGreen));
        } else {
            holder.tvPaymentStatus.setText("PENDING");
            holder.tvPaymentStatus.setTextColor(context.getResources().getColor(R.color.colorRed));
        }
        
        // Set button click listeners
        holder.btnViewDetails.setOnClickListener(v -> {
            if (listener != null) {
                listener.onViewDetailsClick(bill);
            }
        });
        
        holder.btnShare.setOnClickListener(v -> {
            if (listener != null) {
                listener.onShareClick(bill);
            }
        });
        
        holder.btnPrint.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPrintClick(bill);
            }
        });
    }

    @Override
    public int getItemCount() {
        return filteredBills.size();
    }
    
    public void updateData(List<BillModel> newBills) {
        this.bills = newBills;
        this.filteredBills = new ArrayList<>(newBills);
        notifyDataSetChanged();
    }
    
    public void filter(String query) {
        filteredBills.clear();
        if (query.isEmpty()) {
            filteredBills.addAll(bills);
        } else {
            query = query.toLowerCase();
            for (BillModel bill : bills) {
                // Search by bill ID, table number, room number, or staff name
                if ((bill.getBillId() != null && bill.getBillId().toLowerCase().contains(query)) ||
                    (bill.getTableNumber() != null && bill.getTableNumber().toLowerCase().contains(query)) ||
                    (bill.getRoomNumber() != null && bill.getRoomNumber().toLowerCase().contains(query)) ||
                    (bill.getStaffName() != null && bill.getStaffName().toLowerCase().contains(query))) {
                    filteredBills.add(bill);
                }
            }
        }
        notifyDataSetChanged();
    }
    
    public void filterByPaymentMethod(String paymentMethod) {
        filteredBills.clear();
        
        if (paymentMethod == null || paymentMethod.equals("ALL")) {
            filteredBills.addAll(bills);
        } else {
            for (BillModel bill : bills) {
                if (bill.getPaymentMethod() != null && 
                    bill.getPaymentMethod().equalsIgnoreCase(paymentMethod)) {
                    filteredBills.add(bill);
                }
            }
        }
        
        notifyDataSetChanged();
    }
    
    public void filterByDateRange(long startTime, long endTime) {
        filteredBills.clear();
        
        for (BillModel bill : bills) {
            // Get bill timestamp
            long billTime = 0;
            if (bill.getBillTime() != null) {
                billTime = bill.getBillTime().toDate().getTime();
            } else if (bill.getTimestamp() > 0) {
                billTime = bill.getTimestamp();
            }
            
            // Add bill if it falls within the date range
            if (billTime >= startTime && billTime <= endTime) {
                filteredBills.add(bill);
            }
        }
        
        notifyDataSetChanged();
    }

    public static class BillViewHolder extends RecyclerView.ViewHolder {
        TextView tvBillId, tvBillDate, tvAmount, tvLocation, tvPaymentMethod, tvPaymentStatus;
        MaterialButton btnViewDetails, btnShare, btnPrint;

        public BillViewHolder(@NonNull View itemView) {
            super(itemView);
            tvBillId = itemView.findViewById(R.id.tvBillId);
            tvBillDate = itemView.findViewById(R.id.tvBillDate);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvPaymentMethod = itemView.findViewById(R.id.tvPaymentMethod);
            tvPaymentStatus = itemView.findViewById(R.id.tvPaymentStatus);
            btnViewDetails = itemView.findViewById(R.id.btnViewDetails);
            btnShare = itemView.findViewById(R.id.btnShare);
            btnPrint = itemView.findViewById(R.id.btnPrint);
        }
    }
} 