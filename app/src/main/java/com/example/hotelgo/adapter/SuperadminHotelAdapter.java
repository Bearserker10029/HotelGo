package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.SuperadminHotel;

import java.util.List;

public class SuperadminHotelAdapter extends RecyclerView.Adapter<SuperadminHotelAdapter.HotelViewHolder> {

    public interface OnHotelClickListener {
        void onHotelClick(SuperadminHotel hotel);
    }

    private final List<SuperadminHotel> lista;
    private final Context context;
    private final OnHotelClickListener listener;

    public SuperadminHotelAdapter(List<SuperadminHotel> lista, Context context, OnHotelClickListener listener) {
        this.lista = lista;
        this.context = context;
        this.listener = listener;
    }

    public class HotelViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvDetalles, tvEstado;
        ImageView imgHotel;
        View viewDot;

        public HotelViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvSuperHotelNombre);
            tvDetalles = itemView.findViewById(R.id.tvSuperHotelDetalles);
            tvEstado = itemView.findViewById(R.id.tvSuperHotelEstado);
            imgHotel = itemView.findViewById(R.id.imgSuperHotel);
            viewDot = itemView.findViewById(R.id.viewSuperHotelDot);
        }
    }

    @NonNull
    @Override
    public HotelViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_superadmin_hotel, parent, false);
        return new HotelViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HotelViewHolder holder, int position) {
        SuperadminHotel h = lista.get(position);
        holder.tvNombre.setText(h.getNombre());
        holder.tvEstado.setText(h.getEstado());
        // La misma foto que ve el cliente: imagenUrl del hotel en Firestore. Se lee del propio hotel del superadmin:
        // HotelRepository solo se inicia en las sesiones de cliente y admin, así que aquí nunca encontraba el hotel.
        com.example.hotelgo.util.ImageLoader.show(holder.imgHotel, h.getImageUrl());

        // Formatear la cadena de detalles: "Ciudad • XX hab. • X.X★"
        String detalles = h.getCiudad() + " • " + h.getHabitaciones() + " hab.";
        if (!h.getCadena().isEmpty() || !h.getSede().isEmpty()) {
            String marca = h.getCadena().isEmpty() ? h.getSede()
                    : h.getSede().isEmpty() ? h.getCadena() : h.getCadena() + " – " + h.getSede();
            detalles = marca + " • " + detalles;
        }
        if (h.getValoracion() > 0) {
            detalles += " • " + h.getValoracion() + "★";
        }
        holder.tvDetalles.setText(detalles);

        // Control de color para el punto de estado
        if (h.getEstado().equalsIgnoreCase("Suspendido")) {
            holder.viewDot.setBackgroundResource(R.drawable.bg_dot_solid_red);
        } else if (h.getEstado().equalsIgnoreCase("Pendiente")) {
            holder.viewDot.setBackgroundResource(R.drawable.bg_dot_gold);
        } else {
            holder.viewDot.setBackgroundResource(R.drawable.bg_dot_green);
        }

        holder.itemView.setOnClickListener(v -> listener.onHotelClick(h));
    }

    @Override
    public int getItemCount() { return lista.size(); }
}