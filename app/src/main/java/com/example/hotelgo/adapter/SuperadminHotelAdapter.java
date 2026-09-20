package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
        TextView tvNombre, tvCiudad, tvTipo, tvEstado, tvIngresos;

        public HotelViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvSuperHotelNombre);
            tvCiudad = itemView.findViewById(R.id.tvSuperHotelCiudad);
            tvTipo = itemView.findViewById(R.id.tvSuperHotelTipo);
            tvEstado = itemView.findViewById(R.id.tvSuperHotelEstado);
            tvIngresos = itemView.findViewById(R.id.tvSuperHotelIngresos);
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
        holder.tvCiudad.setText(h.getCiudad());
        holder.tvTipo.setText(h.getTipo());
        holder.tvEstado.setText(h.getEstado());
        holder.tvIngresos.setText(h.getIngresos());
        holder.itemView.setOnClickListener(v -> listener.onHotelClick(h));
    }

    @Override
    public int getItemCount() { return lista.size(); }
}
