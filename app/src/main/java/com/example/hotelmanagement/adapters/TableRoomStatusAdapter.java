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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Adapter for displaying table and room status in a RecyclerView
 */
public class TableRoomStatusAdapter extends RecyclerView.Adapter<TableRoomStatusAdapter.ViewHolder> {
    private final Context context;
    private List<TableRoomStatus> statusList;
    private final boolean isTable; // true if this adapter is for tables, false for rooms

    /**
     * Constructor for TableRoomStatusAdapter
     * @param context Context for inflating views
     * @param statusList List of TableRoomStatus objects
     * @param isTable true if this adapter is for tables, false for rooms
     */
    public TableRoomStatusAdapter(Context context, List<TableRoomStatus> statusList, boolean isTable) {
        this.context = context;
        this.statusList = statusList;
        this.isTable = isTable;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_table_room_status, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        TableRoomStatus status = statusList.get(position);
        
        // Set the number text (e.g., "Table 1" or "Room 101")
        String prefix = isTable ? "Table " : "Room ";
        holder.tvNumber.setText(prefix + status.number);
        
        // Set the status text and color
        if (status.isAllocated) {
            holder.tvStatus.setText("Occupied");
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.colorOccupied));
            holder.statusIndicator.setBackgroundColor(ContextCompat.getColor(context, R.color.colorOccupied));
        } else {
            holder.tvStatus.setText("Available");
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.colorAvailable));
            holder.statusIndicator.setBackgroundColor(ContextCompat.getColor(context, R.color.colorAvailable));
        }
    }

    @Override
    public int getItemCount() {
        return statusList.size();
    }

    /**
     * Update the status list and refresh the adapter
     * @param newStatusList New list of TableRoomStatus objects
     */
    public void updateStatus(List<TableRoomStatus> newStatusList) {
        this.statusList = newStatusList;
        notifyDataSetChanged();
    }

    /**
     * ViewHolder class for holding references to the item views
     */
    static class ViewHolder extends RecyclerView.ViewHolder {
        View statusIndicator;
        TextView tvNumber;
        TextView tvStatus;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            statusIndicator = itemView.findViewById(R.id.statusIndicator);
            tvNumber = itemView.findViewById(R.id.tvNumber);
            tvStatus = itemView.findViewById(R.id.tvStatus);
        }
    }

    /**
     * Inner class to represent the status of a table or room
     */
    public static class TableRoomStatus {
        public final String number;
        public final boolean isAllocated;

        /**
         * Constructor for TableRoomStatus
         * @param number Table or room number
         * @param isAllocated true if allocated, false if available
         */
        public TableRoomStatus(String number, boolean isAllocated) {
            this.number = number;
            this.isAllocated = isAllocated;
        }

        /**
         * Convert a map of allocated items to a list of TableRoomStatus objects
         * @param allocatedMap Map of allocated items (key = item number, value = allocation status)
         * @param isTable true if these are tables, false if rooms
         * @return List of TableRoomStatus objects
         */
        public static List<TableRoomStatus> fromMap(Map<String, Boolean> allocatedMap, boolean isTable) {
            List<TableRoomStatus> statusList = new ArrayList<>();
            
            // Create a map with all available items
            Map<String, Boolean> fullMap = new HashMap<>();
            
            // Add default tables (1-15) or rooms (101-115)
            if (isTable) {
                for (int i = 1; i <= 15; i++) {
                    fullMap.put(String.valueOf(i), false);
                }
            } else {
                for (int i = 101; i <= 115; i++) {
                    fullMap.put(String.valueOf(i), false);
                }
            }
            
            // Mark items as allocated based on the provided map
            for (Map.Entry<String, Boolean> entry : allocatedMap.entrySet()) {
                fullMap.put(entry.getKey(), entry.getValue());
            }
            
            // Convert to list of TableRoomStatus objects
            for (Map.Entry<String, Boolean> entry : fullMap.entrySet()) {
                statusList.add(new TableRoomStatus(entry.getKey(), entry.getValue()));
            }
            
            return statusList;
        }
    }
} 