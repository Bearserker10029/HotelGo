package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.PriceLine;

import java.util.List;

public class PriceLineAdapter extends RecyclerView.Adapter<PriceLineAdapter.LineViewHolder> {

    private final List<PriceLine> lines;

    public PriceLineAdapter(List<PriceLine> lines) {
        this.lines = lines;
    }

    @NonNull
    @Override
    public LineViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_price_line, parent, false);
        return new LineViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LineViewHolder holder, int position) {
        PriceLine line = lines.get(position);
        holder.label.setText(line.getLabel());
        holder.value.setText(line.getValue());
    }

    @Override
    public int getItemCount() {
        return lines.size();
    }

    static class LineViewHolder extends RecyclerView.ViewHolder {
        TextView label, value;

        LineViewHolder(@NonNull View itemView) {
            super(itemView);
            label = itemView.findViewById(R.id.tvPriceLabel);
            value = itemView.findViewById(R.id.tvPriceValue);
        }
    }
}
