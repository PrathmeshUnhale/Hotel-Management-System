package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.Order;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class OrderAdapter extends ListAdapter<Order, OrderAdapter.OrderViewHolder> {
    private static final DiffUtil.ItemCallback<Order> DIFF_CALLBACK = new DiffUtil.ItemCallback<Order>() {
        @Override
        public boolean areItemsTheSame(@NonNull Order oldItem, @NonNull Order newItem) {
            return oldItem.getOrderId().equals(newItem.getOrderId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Order oldItem, @NonNull Order newItem) {
            return oldItem.equals(newItem);
        }
    };

    private final OnOrderClickListener listener;
    private final SimpleDateFormat dateFormat;

    public OrderAdapter(Context context, OnOrderClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
        this.dateFormat = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_order, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        Order order = getItem(position);
        holder.bind(order, listener);
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvOrderId;
        private final TextView tvTableNumber;
        private final TextView tvStatus;
        private final TextView tvItems;
        private final TextView tvTotalAmount;
        private final TextView tvTimestamp;
        private final TextView tvCustomerName;

        OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderId = itemView.findViewById(R.id.tvOrderId);
            tvTableNumber = itemView.findViewById(R.id.tvTableNumber);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvItems = itemView.findViewById(R.id.tvItems);
            tvTotalAmount = itemView.findViewById(R.id.tvTotalAmount);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
            tvCustomerName = itemView.findViewById(R.id.tvCustomerName);
        }

        void bind(Order order, OnOrderClickListener listener) {
            tvOrderId.setText(String.format("Order #%s", order.getOrderId()));
            tvTableNumber.setText(String.format("Table: %s", order.getTableNumber()));
            tvStatus.setText(String.format("Status: %s", order.getStatus()));
            tvItems.setText(String.format("Items: %d", order.getItemCount()));
            tvTotalAmount.setText(String.format("Total: $%.2f", order.getTotalAmount()));
            tvTimestamp.setText(order.getTimestamp());
            tvCustomerName.setText(order.getCustomerName());

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onOrderClick(order);
                }
            });
        }
    }

    public interface OnOrderClickListener {
        void onOrderClick(Order order);
    }
} 