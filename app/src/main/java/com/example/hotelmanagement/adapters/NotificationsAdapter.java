package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Adapter for displaying notifications to staff about order status changes
 */
public class NotificationsAdapter extends RecyclerView.Adapter<NotificationsAdapter.NotificationViewHolder> {
    
    private final Context context;
    private final List<Map<String, Object>> notifications;
    private final NotificationClickListener listener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());
    
    public interface NotificationClickListener {
        void onNotificationClick(Map<String, Object> notification);
    }
    
    public NotificationsAdapter(Context context, List<Map<String, Object>> notifications, 
                                NotificationClickListener listener) {
        this.context = context;
        this.notifications = notifications;
        this.listener = listener;
    }
    
    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_notification, parent, false);
        return new NotificationViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        Map<String, Object> notification = notifications.get(position);
        
        // Set message
        holder.tvMessage.setText((String) notification.get("message"));
        
        // Set time
        long timestamp = (long) notification.get("timestamp");
        holder.tvTime.setText(dateFormat.format(new Date(timestamp)));
        
        // Set read status
        boolean isRead = (boolean) notification.get("read");
        if (isRead) {
            holder.cardView.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.colorLightGray));
            holder.tvMessage.setTextColor(
                    ContextCompat.getColor(context, R.color.colorTextDark));
            holder.tvTime.setTextColor(
                    ContextCompat.getColor(context, R.color.colorTextLight));
        } else {
            holder.cardView.setCardBackgroundColor(
                    ContextCompat.getColor(context, R.color.colorPrimary));
            holder.tvMessage.setTextColor(
                    ContextCompat.getColor(context, android.R.color.white));
            holder.tvTime.setTextColor(
                    ContextCompat.getColor(context, R.color.colorLightGray));
        }
        
        // Set click listener
        holder.cardView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onNotificationClick(notification);
            }
        });
    }
    
    @Override
    public int getItemCount() {
        return notifications.size();
    }
    
    static class NotificationViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        TextView tvMessage;
        TextView tvTime;
        
        public NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardNotification);
            tvMessage = itemView.findViewById(R.id.textMessage);
            tvTime = itemView.findViewById(R.id.textTime);
        }
    }
} 