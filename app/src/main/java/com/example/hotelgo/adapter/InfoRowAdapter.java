package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.InfoRow;

import java.util.List;

public class InfoRowAdapter extends RecyclerView.Adapter<InfoRowAdapter.InfoViewHolder> {

    private final List<InfoRow> rows;

    public InfoRowAdapter(List<InfoRow> rows) {
        this.rows = rows;
    }

    @NonNull
    @Override
    public InfoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_info_row, parent, false);
        return new InfoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull InfoViewHolder holder, int position) {
        InfoRow row = rows.get(position);
        holder.icon.setImageResource(row.getIconRes());
        holder.text.setText(row.getText());
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class InfoViewHolder extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView text;

        InfoViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.imgInfoIcon);
            text = itemView.findViewById(R.id.tvInfoText);
        }
    }
}
