package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Reservation;

import java.util.List;

public class ReservationAdapter extends RecyclerView.Adapter<ReservationAdapter.ReservationViewHolder> {

    public interface OnReservationClickListener {
        void onReservationClick(Reservation reservation);
    }

    private final List<Reservation> lista;
    private final Context context;
    private final OnReservationClickListener listener;

    public ReservationAdapter(List<Reservation> lista, Context context, OnReservationClickListener listener) {
        this.lista = lista;
        this.context = context;
        this.listener = listener;
    }

    public class ReservationViewHolder extends RecyclerView.ViewHolder {
        TextView tvHotel, tvHabitacion, tvFechas, tvEstado, tvPrecio;

        public ReservationViewHolder(@NonNull View itemView) {
            super(itemView);
            tvHotel = itemView.findViewById(R.id.tvReservHotel);
            tvHabitacion = itemView.findViewById(R.id.tvReservHabitacion);
            tvFechas = itemView.findViewById(R.id.tvReservFechas);
            tvEstado = itemView.findViewById(R.id.tvReservEstado);
            tvPrecio = itemView.findViewById(R.id.tvReservPrecio);
        }
    }

    @NonNull
    @Override
    public ReservationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_reservation, parent, false);
        return new ReservationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReservationViewHolder holder, int position) {
        Reservation r = lista.get(position);
        holder.tvHotel.setText(r.getHotel());
        holder.tvHabitacion.setText(r.getHabitacion());
        holder.tvFechas.setText(r.getFechaCheckin() + " → " + r.getFechaCheckout());
        holder.tvEstado.setText(r.getEstado());
        holder.tvPrecio.setText(r.getPrecio());
        holder.itemView.setOnClickListener(v -> listener.onReservationClick(r));
    }

    @Override
    public int getItemCount() { return lista.size(); }
}
