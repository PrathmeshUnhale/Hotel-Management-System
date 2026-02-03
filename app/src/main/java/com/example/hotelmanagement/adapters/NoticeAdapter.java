package com.example.hotelmanagement.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelmanagement.R;
import com.example.hotelmanagement.models.NoticeModel;

import java.util.ArrayList;
import java.util.List;

public class NoticeAdapter extends RecyclerView.Adapter<NoticeAdapter.NoticeViewHolder> {

    private List<NoticeModel> notices;
    private final Context context;
    private final OnNoticeClickListener listener;

    public interface OnNoticeClickListener {
        void onNoticeClick(NoticeModel notice, int position);
        void onNoticeLongClick(NoticeModel notice, int position, View view);
    }

    public NoticeAdapter(Context context, OnNoticeClickListener listener) {
        this.context = context;
        this.listener = listener;
        this.notices = new ArrayList<>();
    }

    public void setNotices(List<NoticeModel> notices) {
        this.notices = notices;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NoticeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notice, parent, false);
        return new NoticeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoticeViewHolder holder, int position) {
        NoticeModel notice = notices.get(position);
        
        // Set data to views
        holder.titleTextView.setText(notice.getTitle());
        holder.messageTextView.setText(notice.getMessage());
        holder.dateTextView.setText(notice.getDate());
        holder.typeTextView.setText(notice.getType());
        
        // Set click listeners
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onNoticeClick(notice, position);
            }
        });
        
        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) {
                listener.onNoticeLongClick(notice, position, v);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return notices != null ? notices.size() : 0;
    }

    static class NoticeViewHolder extends RecyclerView.ViewHolder {
        TextView titleTextView;
        TextView messageTextView;
        TextView dateTextView;
        TextView typeTextView;

        NoticeViewHolder(View itemView) {
            super(itemView);
            titleTextView = itemView.findViewById(R.id.tvTitle);
            messageTextView = itemView.findViewById(R.id.tvMessage);
            dateTextView = itemView.findViewById(R.id.tvDate);
            typeTextView = itemView.findViewById(R.id.tvType);
        }
    }
} 