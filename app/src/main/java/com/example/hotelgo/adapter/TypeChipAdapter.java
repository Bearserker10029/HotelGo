package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;

import java.util.List;

/** Chips de selección única (por ejemplo, el tipo de habitación). */
public class TypeChipAdapter extends RecyclerView.Adapter<TypeChipAdapter.ChipViewHolder> {

    public interface OnTypeClickListener {
        void onTypeClick(String type);
    }

    private final List<String> types;
    private final OnTypeClickListener listener;
    private String selected;

    public TypeChipAdapter(List<String> types, String selected, OnTypeClickListener listener) {
        this.types = types;
        this.selected = selected;
        this.listener = listener;
    }

    public void setSelected(String selected) {
        this.selected = selected;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ChipViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        TextView chip = (TextView) LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_filter_chip, parent, false);
        return new ChipViewHolder(chip);
    }

    @Override
    public void onBindViewHolder(@NonNull ChipViewHolder holder, int position) {
        String type = types.get(position);
        boolean active = type.equals(selected);
        holder.chip.setText(type);
        holder.chip.setBackgroundResource(active ? R.drawable.bg_chip_active : R.drawable.bg_chip_inactive);
        holder.chip.setTextColor(ContextCompat.getColor(holder.chip.getContext(),
                active ? R.color.hg_ink : R.color.hg_gray_nav));
        holder.chip.setOnClickListener(v -> listener.onTypeClick(type));
    }

    @Override
    public int getItemCount() {
        return types.size();
    }

    static class ChipViewHolder extends RecyclerView.ViewHolder {
        final TextView chip;

        ChipViewHolder(@NonNull TextView itemView) {
            super(itemView);
            chip = itemView;
        }
    }
}
