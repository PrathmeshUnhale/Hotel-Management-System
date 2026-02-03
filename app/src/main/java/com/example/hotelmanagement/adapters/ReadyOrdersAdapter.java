package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ReadyOrdersAdapter extends RecyclerView.Adapter<ReadyOrdersAdapter.ReadyOrderViewHolder> {
    private List<FoodOrderModel> readyOrders;
    private OnOrderActionListener listener;
    private OnOrderClickListener orderClickListener;
    private SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private Context context;

    public interface OnOrderActionListener {
        void onMarkAsDelivered(FoodOrderModel order);
    }

    public interface OnOrderClickListener {
        void onOrderClick(FoodOrderModel order);
    }

    public ReadyOrdersAdapter(List<FoodOrderModel> readyOrders, OnOrderActionListener listener, Context context) {
        this.readyOrders = readyOrders;
        this.listener = listener;
        this.context = context;
    }

    public void setOnOrderClickListener(OnOrderClickListener listener) {
        this.orderClickListener = listener;
    }

    @NonNull
    @Override
    public ReadyOrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_ready_order, parent, false);
        return new ReadyOrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReadyOrderViewHolder holder, int position) {
        FoodOrderModel order = readyOrders.get(position);
        holder.bind(order);
    }

    @Override
    public int getItemCount() {
        return readyOrders.size();
    }

    class ReadyOrderViewHolder extends RecyclerView.ViewHolder {
        private TextView tvOrderId;
        private TextView tvStatus;
        private TextView tvLocation;
        private TextView tvReadyTime;
        private TextView tvItemsCount;
        private MaterialButton btnMarkDelivered;

        ReadyOrderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderId = itemView.findViewById(R.id.tvOrderId);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvReadyTime = itemView.findViewById(R.id.tvReadyTime);
            tvItemsCount = itemView.findViewById(R.id.tvItemsCount);
            btnMarkDelivered = itemView.findViewById(R.id.btnMarkDelivered);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && orderClickListener != null) {
                    orderClickListener.onOrderClick(readyOrders.get(position));
                }
            });
        }

        void bind(FoodOrderModel order) {
            // Set order ID
            tvOrderId.setText("Order #" + order.getOrderId());
            
            // Set status with appropriate color
            String status = order.getStatus();
            tvStatus.setText(status);
            int statusColor = getStatusColor(status);
            tvStatus.setBackgroundTintList(ColorStateList.valueOf(statusColor));
            
            // Set location (table or room)
            String location = order.getTableNumber() != null ? 
                    "Table " + order.getTableNumber() : 
                    "Room " + order.getRoomNumber();
            tvLocation.setText(location);
            
            // Set ready time
            if (order.getReadyTime() != null) {
                tvReadyTime.setText("Ready at: " + timeFormat.format(order.getReadyTimeAsDate()));
            } else {
                tvReadyTime.setText("Time not set");
            }
            
            // Set items count with total items
            List<Map<String, Object>> items = order.getItems();
            int itemsCount = items != null ? items.size() : 0;
            int totalItems = 0;
            if (items != null) {
                for (Map<String, Object> item : items) {
                    Object quantity = item.get("quantity");
                    if (quantity instanceof Number) {
                        totalItems += ((Number) quantity).intValue();
                    }
                }
            }
            tvItemsCount.setText(itemsCount + " items (" + totalItems + " total)");
            
            // Setup mark as delivered button
            btnMarkDelivered.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onMarkAsDelivered(order);
                }
            });
        }

        private int getStatusColor(String status) {
            switch (status) {
                case "READY":
                    return context.getResources().getColor(R.color.status_ready);
                case "DELIVERED":
                    return context.getResources().getColor(R.color.status_delivered);
                case "COMPLETED":
                    return context.getResources().getColor(R.color.status_completed);
                default:
                    return context.getResources().getColor(R.color.primary);
            }
        }
    }
} 