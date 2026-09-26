package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.AppNotification;

import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClick(AppNotification notification);
    }

    private final List<AppNotification> notifications;
    private final OnNotificationClickListener listener;

    public NotificationAdapter(List<AppNotification> notifications, OnNotificationClickListener listener) {
        this.notifications = notifications;
        this.listener = listener;
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new NotificationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        AppNotification notification = notifications.get(position);
        holder.title.setText(notification.getTitle());
        holder.message.setText(notification.getMessage());
        holder.time.setText(notification.getTime());
        holder.unreadDot.setVisibility(notification.isRead() ? View.GONE : View.VISIBLE);
        holder.itemView.setAlpha(notification.isRead() ? 0.75f : 1f);

        int icon;
        int color;
        switch (notification.getType()) {
            case AppNotification.CHARGE:
                icon = R.drawable.ic_credit_card;
                color = R.color.hg_green;
                break;
            case AppNotification.EXTRA_CHARGE:
                icon = R.drawable.ic_credit_card;
                color = R.color.hg_red;
                break;
            case AppNotification.TAXI:
                icon = R.drawable.ic_taxi;
                color = R.color.hg_gold_dark;
                break;
            case AppNotification.CHAT:
                icon = R.drawable.ic_chat_bubble;
                color = R.color.hg_blue;
                break;
            default:
                icon = R.drawable.ic_calendar;
                color = R.color.hg_orange;
                break;
        }
        holder.icon.setImageResource(icon);
        holder.icon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), color));

        holder.itemView.setOnClickListener(v -> listener.onNotificationClick(notification));
    }

    @Override
    public int getItemCount() {
        return notifications.size();
    }

    static class NotificationViewHolder extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView title, message, time;
        View unreadDot;

        NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.imgNotifIcon);
            title = itemView.findViewById(R.id.tvNotifTitle);
            message = itemView.findViewById(R.id.tvNotifMessage);
            time = itemView.findViewById(R.id.tvNotifTime);
            unreadDot = itemView.findViewById(R.id.notifUnreadDot);
        }
    }
}
