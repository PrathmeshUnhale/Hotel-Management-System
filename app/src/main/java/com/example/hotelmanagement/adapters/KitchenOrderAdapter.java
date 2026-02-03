package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.FoodOrderModel;
import java.util.List;

public class KitchenOrderAdapter extends RecyclerView.Adapter<KitchenOrderAdapter.ViewHolder> {

    private List<FoodOrderModel> orders;
    private Context context;

    public KitchenOrderAdapter(List<FoodOrderModel> orders, Context context) {
        this.orders = orders;
        this.context = context;
    }

    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_kitchen_order, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        FoodOrderModel order = orders.get(position);
        
        // ... existing binding code ...

        // Add payment status with direct color values
        String paymentStatus = order.getPaymentStatus();
        if ("COMPLETED".equals(paymentStatus)) {
            holder.tvPaymentStatus.setTextColor(ContextCompat.getColor(context, android.R.color.holo_green_dark));
            holder.tvPaymentStatus.setText("PAID");
        } else {
            holder.tvPaymentStatus.setTextColor(ContextCompat.getColor(context, android.R.color.holo_orange_dark));
            holder.tvPaymentStatus.setText("PENDING");
        }
    }

    @Override
    public int getItemCount() {
        return orders.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        // ... existing views ...
        TextView tvPaymentStatus;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            // ... existing view bindings ...
            tvPaymentStatus = itemView.findViewById(R.id.tvPaymentStatus);
        }
    }
} 