package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.TaxiService;

import java.util.List;

public class TripHistoryAdapter extends RecyclerView.Adapter<TripHistoryAdapter.TripHistoryViewHolder> {

    public interface OnTripClickListener {
        void onTripClick(TaxiService trip);
    }

    private final List<TaxiService> lista;
    private final Context context;
    private final OnTripClickListener listener;

    public TripHistoryAdapter(List<TaxiService> lista, Context context, OnTripClickListener listener) {
        this.lista = lista;
        this.context = context;
        this.listener = listener;
    }

    public class TripHistoryViewHolder extends RecyclerView.ViewHolder {
        TextView tvRuta, tvFecha, tvMonto;

        public TripHistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvRuta = itemView.findViewById(R.id.tvTripRoute);
            tvFecha = itemView.findViewById(R.id.tvTripDate);
            tvMonto = itemView.findViewById(R.id.tvTripAmount);
        }
    }

    @NonNull
    @Override
    public TripHistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_recent_trip_mock, parent, false);
        return new TripHistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TripHistoryViewHolder holder, int position) {
        TaxiService t = lista.get(position);
        holder.tvRuta.setText(t.getHotel().getName() + " → " + t.getAirport().getName());
        holder.tvFecha.setText("Ayer, 04:45 pm"); // Fecha simulada para el historial
        holder.tvMonto.setText("S/ 45");
        
        holder.itemView.setOnClickListener(v -> listener.onTripClick(t));
    }

    @Override
    public int getItemCount() { return lista.size(); }
}
