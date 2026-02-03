package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.FoodOrderModel;
import com.example.hotelmanagement.utils.CurrencyUtils;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FoodOrderPaymentAdapter extends RecyclerView.Adapter<FoodOrderPaymentAdapter.OrderViewHolder> {

    private final Context context;
    private final List<FoodOrderModel> ordersList;
    private OnOrderSelectedListener orderSelectedListener;

    public interface OnOrderSelectedListener {
        void onOrderSelected(FoodOrderModel order, boolean isSelected);
    }

    public FoodOrderPaymentAdapter(Context context, List<FoodOrderModel> ordersList) {
        this.context = context;
        this.ordersList = ordersList;
    }

    public void setOnOrderSelectedListener(OnOrderSelectedListener listener) {
        this.orderSelectedListener = listener;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_food_order_payment, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        FoodOrderModel order = ordersList.get(position);

        // Set order ID (shortened for display)
        holder.tvOrderId.setText(order.getOrderId().substring(0, 8));

        // Set order time
        if (order.getOrderTime() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault());
            holder.tvOrderTime.setText(sdf.format(order.getOrderTime().toDate()));
        } else {
            holder.tvOrderTime.setText("N/A");
        }

        // Set location (table or room)
        String location = !order.getTableNumber().isEmpty() ?
                "Table " + order.getTableNumber() :
                "Room " + order.getRoomNumber();
        holder.tvLocation.setText(location);

        // Set waiter name
        holder.tvWaiter.setText(order.getWaiterName());

        // Set total amount
        holder.tvTotal.setText(CurrencyUtils.formatToRupees(order.getTotalAmount()));

        // Set up order items
        setupOrderItems(holder.rvOrderItems, order.getItems());

        // Set checkbox listener
        holder.checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (orderSelectedListener != null) {
                orderSelectedListener.onOrderSelected(order, isChecked);
            }
        });

        // Make the entire item clickable
        holder.itemView.setOnClickListener(v -> {
            holder.checkBox.setChecked(!holder.checkBox.isChecked());
        });

        // Reset checkbox state (important for recycled views)
        holder.checkBox.setChecked(false);
    }

    @Override
    public int getItemCount() {
        return ordersList.size();
    }

    private void setupOrderItems(RecyclerView recyclerView, List<Map<String, Object>> items) {
        OrderItemsAdapter adapter = new OrderItemsAdapter(context, items);
        recyclerView.setLayoutManager(new LinearLayoutManager(context));
        recyclerView.setAdapter(adapter);
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {
        TextView tvOrderId, tvOrderTime, tvLocation, tvWaiter, tvTotal;
        RecyclerView rvOrderItems;
        CheckBox checkBox;

        public OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvOrderId = itemView.findViewById(R.id.tvOrderId);
            tvOrderTime = itemView.findViewById(R.id.tvOrderTime);
            tvLocation = itemView.findViewById(R.id.tvLocation);
            tvWaiter = itemView.findViewById(R.id.tvWaiter);
            tvTotal = itemView.findViewById(R.id.tvTotal);
            rvOrderItems = itemView.findViewById(R.id.rvOrderItems);
            checkBox = itemView.findViewById(R.id.checkBox);
        }
    }

    // Adapter for the order items RecyclerView
    private static class OrderItemsAdapter extends RecyclerView.Adapter<OrderItemsAdapter.ItemViewHolder> {
        private final Context context;
        private final List<Map<String, Object>> items;

        public OrderItemsAdapter(Context context, List<Map<String, Object>> items) {
            this.context = context;
            this.items = items;
        }

        @NonNull
        @Override
        public ItemViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_order_food_simple, parent, false);
            return new ItemViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ItemViewHolder holder, int position) {
            Map<String, Object> item = items.get(position);

            // Set item name and quantity
            String itemName = (String) item.get("name");
            int quantity = getItemQuantity(item);

            holder.tvItemName.setText(String.format(Locale.getDefault(), "%s x%d", itemName, quantity));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        private int getItemQuantity(Map<String, Object> item) {
            // Safely handle quantity with null check and type conversion
            int quantity = 1;
            Object quantityObj = item.get("quantity");
            if (quantityObj != null) {
                if (quantityObj instanceof Integer) {
                    quantity = (Integer) quantityObj;
                } else if (quantityObj instanceof Long) {
                    quantity = ((Long) quantityObj).intValue();
                } else if (quantityObj instanceof Double) {
                    quantity = ((Double) quantityObj).intValue();
                } else if (quantityObj instanceof String) {
                    try {
                        quantity = Integer.parseInt((String) quantityObj);
                    } catch (NumberFormatException e) {
                        quantity = 1;
                    }
                } else if (quantityObj instanceof Number) {
                    quantity = ((Number) quantityObj).intValue();
                }
            }
            return quantity;
        }

        static class ItemViewHolder extends RecyclerView.ViewHolder {
            TextView tvItemName;

            public ItemViewHolder(@NonNull View itemView) {
                super(itemView);
                tvItemName = itemView.findViewById(R.id.tvItemName);
            }
        }
    }
} 