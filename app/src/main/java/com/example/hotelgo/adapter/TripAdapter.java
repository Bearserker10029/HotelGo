package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Trip;

import java.util.List;

public class TripAdapter extends RecyclerView.Adapter<TripAdapter.TripViewHolder> {

    public interface OnAcceptClickListener {
        void onAccept(Trip trip);
    }

    private final List<Trip> lista;
    private final Context context;
    private final OnAcceptClickListener listener;

    public TripAdapter(List<Trip> lista, Context context, OnAcceptClickListener listener) {
        this.lista = lista;
        this.context = context;
        this.listener = listener;
    }

    public class TripViewHolder extends RecyclerView.ViewHolder {
        TextView tvPasajero, tvRef, tvPrecio, tvOrigen, tvDestino, tvDistancia, btnAceptar;

        public TripViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPasajero = itemView.findViewById(R.id.tvPassengerName);
            tvRef = itemView.findViewById(R.id.tvRef);
            tvPrecio = itemView.findViewById(R.id.tvPrice);
            tvOrigen = itemView.findViewById(R.id.tvOrigin);
            tvDestino = itemView.findViewById(R.id.tvDestination);
            tvDistancia = itemView.findViewById(R.id.tvDistanceTime);
            btnAceptar = itemView.findViewById(R.id.btnAcceptTrip);
        }
    }

    @NonNull
    @Override
    public TripViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_trip_available_mock, parent, false);
        return new TripViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TripViewHolder holder, int position) {
        Trip trip = lista.get(position);
        holder.tvPasajero.setText(trip.getPasajero());
        holder.tvRef.setText("Ref: " + trip.getRef());
        holder.tvPrecio.setText(trip.getPrecio());
        holder.tvOrigen.setText(trip.getOrigen());
        holder.tvDestino.setText(trip.getDestino());
        holder.tvDistancia.setText(trip.getDistancia() + "   •   ~" + trip.getTiempo());
        holder.btnAceptar.setOnClickListener(v -> listener.onAccept(trip));
    }

    @Override
    public int getItemCount() { return lista.size(); }
}
