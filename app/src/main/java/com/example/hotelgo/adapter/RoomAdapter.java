package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Room;

import java.util.ArrayList;
import java.util.List;

public class RoomAdapter extends RecyclerView.Adapter<RoomAdapter.RoomViewHolder> {

    public interface OnRoomClickListener {
        void onRoomClick(Room room);
    }

    private final List<Room> listaOriginal;
    private List<Room> listaFiltrada;
    private final Context context;
    private final OnRoomClickListener listener;

    public RoomAdapter(List<Room> lista, Context context, OnRoomClickListener listener) {
        this.listaOriginal = lista;
        this.listaFiltrada = new ArrayList<>(lista);
        this.context = context;
        this.listener = listener;
    }

    public void filtrar(String estado) {
        listaFiltrada = new ArrayList<>();
        for (Room r : listaOriginal) {
            if (estado.equals("all") || r.getEstado().equals(estado)) {
                listaFiltrada.add(r);
            }
        }
        notifyDataSetChanged();
    }

    public class RoomViewHolder extends RecyclerView.ViewHolder {
        TextView tvNumero, tvTipo, tvPrecio, tvEstado;

        public RoomViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNumero = itemView.findViewById(R.id.tvRoomNumero);
            tvTipo = itemView.findViewById(R.id.tvRoomTipo);
            tvPrecio = itemView.findViewById(R.id.tvRoomPrecio);
            tvEstado = itemView.findViewById(R.id.tvRoomEstado);
        }
    }

    @NonNull
    @Override
    public RoomViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_room, parent, false);
        return new RoomViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RoomViewHolder holder, int position) {
        Room room = listaFiltrada.get(position);
        holder.tvNumero.setText("Hab. " + room.getNumero());
        holder.tvTipo.setText(room.getTipo());
        holder.tvPrecio.setText(room.getPrecio());
        holder.tvEstado.setText(estadoLabel(room.getEstado()));
        int color = estadoColor(room.getEstado());
        holder.tvEstado.setTextColor(ContextCompat.getColor(context, color));
        holder.itemView.setOnClickListener(v -> listener.onRoomClick(room));
    }

    private String estadoLabel(String estado) {
        switch (estado) {
            case "available": return "Disponible";
            case "occupied": return "Ocupada";
            case "maintenance": return "Mantenimiento";
            default: return estado;
        }
    }

    private int estadoColor(String estado) {
        switch (estado) {
            case "available": return R.color.hg_green;
            case "occupied": return R.color.hg_orange;
            case "maintenance": return R.color.hg_red;
            default: return R.color.hg_gray;
        }
    }

    @Override
    public int getItemCount() { return listaFiltrada.size(); }
}
