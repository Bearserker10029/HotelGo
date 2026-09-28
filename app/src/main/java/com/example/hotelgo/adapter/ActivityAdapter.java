package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.ActivityItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter del RecyclerView "Actividad Reciente" del dashboard admin.
 */
public class ActivityAdapter extends RecyclerView.Adapter<ActivityAdapter.ActivityViewHolder> {

    public interface OnActivityClickListener {
        void onActivityClick(ActivityItem item);
    }

    private List<ActivityItem> items = new ArrayList<>();
    private final Context context;
    private final OnActivityClickListener listener;

    public ActivityAdapter(Context context, OnActivityClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setItems(List<ActivityItem> nuevos) {
        this.items = nuevos == null ? new ArrayList<>() : new ArrayList<>(nuevos);
        notifyDataSetChanged();
    }

    public static class ActivityViewHolder extends RecyclerView.ViewHolder {
        TextView tvBadge, tvTiempo, tvDescripcion;

        public ActivityViewHolder(@NonNull View itemView) {
            super(itemView);
            tvBadge = itemView.findViewById(R.id.tvActivityBadge);
            tvTiempo = itemView.findViewById(R.id.tvActivityTiempo);
            tvDescripcion = itemView.findViewById(R.id.tvActivityDescripcion);
        }
    }

    @NonNull
    @Override
    public ActivityViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_activity, parent, false);
        return new ActivityViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ActivityViewHolder holder, int position) {
        ActivityItem item = items.get(position);
        holder.tvBadge.setText(item.getTituloBadge());
        holder.tvTiempo.setText(item.getTiempo());
        holder.tvDescripcion.setText(item.getDescripcion());

        int badgeBg;
        int badgeColor;
        switch (item.getTipo()) {
            case ActivityItem.TIPO_RESERVA:
                badgeBg = R.drawable.bg_badge_blue;
                badgeColor = R.color.hg_blue;
                break;
            case ActivityItem.TIPO_CHECKIN:
                badgeBg = R.drawable.bg_badge_green;
                badgeColor = R.color.hg_green;
                break;
            case ActivityItem.TIPO_CANCEL:
                badgeBg = R.drawable.bg_badge_red;
                badgeColor = R.color.hg_red;
                break;
            default:
                badgeBg = R.drawable.bg_badge_gold;
                badgeColor = R.color.hg_gold_dark;
                break;
        }
        holder.tvBadge.setBackgroundResource(badgeBg);
        holder.tvBadge.setTextColor(ContextCompat.getColor(context, badgeColor));

        holder.itemView.setOnClickListener(v -> listener.onActivityClick(item));
    }

    @Override
    public int getItemCount() { return items.size(); }
}
