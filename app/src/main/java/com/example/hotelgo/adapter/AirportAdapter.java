package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Airport;

import java.util.List;

public class AirportAdapter extends RecyclerView.Adapter<AirportAdapter.AirportViewHolder> {

    public interface OnAirportSelectedListener {
        void onAirportSelected(Airport airport);
    }

    private final List<Airport> airports;
    private final OnAirportSelectedListener listener;
    private int selectedPosition = 0;

    public AirportAdapter(List<Airport> airports, OnAirportSelectedListener listener) {
        this.airports = airports;
        this.listener = listener;
    }

    public Airport getSelected() {
        return airports.get(selectedPosition);
    }

    @NonNull
    @Override
    public AirportViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_airport, parent, false);
        return new AirportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AirportViewHolder holder, int position) {
        Airport airport = airports.get(position);
        boolean selected = position == selectedPosition;
        holder.name.setText(airport.getName());
        holder.info.setText(airport.getCode() + " • " + airport.getDistance());
        holder.radio.setChecked(selected);
        holder.itemView.setBackgroundResource(selected ? R.drawable.bg_card_selected : R.drawable.bg_input_box);

        holder.itemView.setOnClickListener(v -> {
            int old = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            notifyItemChanged(old);
            notifyItemChanged(selectedPosition);
            listener.onAirportSelected(airports.get(selectedPosition));
        });
    }

    @Override
    public int getItemCount() {
        return airports.size();
    }

    static class AirportViewHolder extends RecyclerView.ViewHolder {
        TextView name, info;
        RadioButton radio;

        AirportViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tvAirportName);
            info = itemView.findViewById(R.id.tvAirportInfo);
            radio = itemView.findViewById(R.id.rbAirport);
        }
    }
}
