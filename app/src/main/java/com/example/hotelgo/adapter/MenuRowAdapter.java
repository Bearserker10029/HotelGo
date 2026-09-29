package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.MenuRow;

import java.util.List;

/**
 * Filas de menú reutilizables. La plantilla se elige al crear el adapter y solo
 * necesita imgRowIcon y tvRowTitle; tvRowSubtitle, tvRowBadge y viewRowDivider son opcionales.
 */
public class MenuRowAdapter extends RecyclerView.Adapter<MenuRowAdapter.RowViewHolder> {

    private final int layoutRes;
    private final List<MenuRow> rows;

    public MenuRowAdapter(@LayoutRes int layoutRes, List<MenuRow> rows) {
        this.layoutRes = layoutRes;
        this.rows = rows;
    }

    @NonNull
    @Override
    public RowViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(layoutRes, parent, false);
        return new RowViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RowViewHolder holder, int position) {
        MenuRow row = rows.get(position);
        holder.icon.setImageResource(row.getIconRes());
        holder.title.setText(row.getTitle());

        if (holder.subtitle != null) {
            holder.subtitle.setText(row.getSubtitle());
            holder.subtitle.setVisibility(row.getSubtitle() == null ? View.GONE : View.VISIBLE);
        }
        if (holder.badge != null) {
            holder.badge.setVisibility(row.getBadge() > 0 ? View.VISIBLE : View.GONE);
            holder.badge.setText(String.valueOf(row.getBadge()));
        }
        if (holder.divider != null) {
            holder.divider.setVisibility(position == getItemCount() - 1 ? View.GONE : View.VISIBLE);
        }
        holder.itemView.setOnClickListener(v -> row.run());
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class RowViewHolder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView title;
        final TextView subtitle;
        final TextView badge;
        final View divider;

        RowViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.imgRowIcon);
            title = itemView.findViewById(R.id.tvRowTitle);
            subtitle = itemView.findViewById(R.id.tvRowSubtitle);
            badge = itemView.findViewById(R.id.tvRowBadge);
            divider = itemView.findViewById(R.id.viewRowDivider);
        }
    }
}
