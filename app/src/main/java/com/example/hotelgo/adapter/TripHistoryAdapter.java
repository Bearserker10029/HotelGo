package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.TripRecord;

import java.util.List;

public class TripHistoryAdapter extends RecyclerView.Adapter<TripHistoryAdapter.TripHistoryViewHolder> {

    public interface OnTripClickListener {
        void onTripClick(TripRecord trip);
    }

    private List<TripRecord> lista;
    private final Context context;
    private final OnTripClickListener listener;

    public TripHistoryAdapter(List<TripRecord> lista, Context context, OnTripClickListener listener) {
        this.lista = lista;
        this.context = context;
        this.listener = listener;
    }

    public void setTrips(List<TripRecord> trips) {
        this.lista = trips;
        notifyDataSetChanged();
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
        TripRecord t = lista.get(position);
        holder.tvRuta.setText(t.getRoute());
        holder.tvFecha.setText(t.getDate());
        holder.tvMonto.setText(String.format(java.util.Locale.US, "S/ %.0f", t.getAmount()));
        
        holder.itemView.setOnClickListener(v -> listener.onTripClick(t));
    }

    @Override
    public int getItemCount() { return lista.size(); }
}
