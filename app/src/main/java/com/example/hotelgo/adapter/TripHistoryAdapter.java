package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.TripHistory;

import java.util.List;

public class TripHistoryAdapter extends RecyclerView.Adapter<TripHistoryAdapter.TripHistoryViewHolder> {

    private final List<TripHistory> lista;
    private final Context context;

    public TripHistoryAdapter(List<TripHistory> lista, Context context) {
        this.lista = lista;
        this.context = context;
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
        TripHistory t = lista.get(position);
        holder.tvRuta.setText(t.getRuta());
        holder.tvFecha.setText(t.getFecha());
        holder.tvMonto.setText(t.getMonto());
    }

    @Override
    public int getItemCount() { return lista.size(); }
}
