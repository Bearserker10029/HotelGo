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
import com.example.hotelgo.model.Hotel;

import java.util.List;

public class HotelAdapter extends RecyclerView.Adapter<HotelAdapter.HotelViewHolder> {

    public interface OnHotelClickListener {
        void onHotelClick(Hotel hotel);
    }

    private final List<Hotel> lista;
    private final Context context;
    private final OnHotelClickListener listener;

    public HotelAdapter(List<Hotel> lista, Context context, OnHotelClickListener listener) {
        this.lista = lista;
        this.context = context;
        this.listener = listener;
    }

    public class HotelViewHolder extends RecyclerView.ViewHolder {
        ImageView ivHotel;
        TextView tvNombre, tvUbicacion, tvRating, tvPrecio;

        public HotelViewHolder(@NonNull View itemView) {
            super(itemView);
            ivHotel = itemView.findViewById(R.id.ivHotelItem);
            tvNombre = itemView.findViewById(R.id.tvHotelNombre);
            tvUbicacion = itemView.findViewById(R.id.tvHotelUbicacion);
            tvRating = itemView.findViewById(R.id.tvHotelRating);
            tvPrecio = itemView.findViewById(R.id.tvHotelPrecio);
        }
    }

    @NonNull
    @Override
    public HotelViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_hotel, parent, false);
        return new HotelViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HotelViewHolder holder, int position) {
        Hotel hotel = lista.get(position);
        holder.ivHotel.setImageResource(hotel.getImagenRes());
        holder.tvNombre.setText(hotel.getNombre());
        holder.tvUbicacion.setText(hotel.getUbicacion());
        holder.tvRating.setText(String.valueOf(hotel.getRating()));
        holder.tvPrecio.setText(hotel.getPrecio());
        holder.itemView.setOnClickListener(v -> listener.onHotelClick(hotel));
    }

    @Override
    public int getItemCount() { return lista.size(); }
}
