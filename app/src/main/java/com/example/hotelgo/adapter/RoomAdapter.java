package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.util.ImageLoader;
import com.example.hotelgo.model.Room;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RoomAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_ADMIN = 0;
    private static final int TYPE_CLIENT = 1;

    public interface OnRoomClickListener {
        void onRoomClick(Room room);
    }

    private List<Room> listaOriginal;
    private List<Room> listaFiltrada;
    private String estadoActual = "all";
    private String queryActual = "";
    private final Context context;
    private final OnRoomClickListener listener;
    private final boolean isClient;
    /** Cliente: habitaciones elegidas (se marcan con "✓ Seleccionada"). */
    private java.util.Set<Integer> selectedIds;

    public void setSelectedIds(java.util.Set<Integer> ids) {
        this.selectedIds = ids;
        notifyDataSetChanged();
    }

    // Admin constructor
    public RoomAdapter(List<Room> lista, Context context, OnRoomClickListener listener) {
        this.listaOriginal = lista;
        this.listaFiltrada = new ArrayList<>(lista);
        this.context = context;
        this.listener = listener;
        this.isClient = false;
    }

    // Client constructor
    public RoomAdapter(List<Room> rooms, OnRoomClickListener listener) {
        this.listaOriginal = rooms;
        this.listaFiltrada = new ArrayList<>(rooms);
        this.context = null; // Context will be retrieved from parent in onCreateViewHolder
        this.listener = listener;
        this.isClient = true;
    }

    public void filtrar(String estado) {
        if (isClient) return;
        estadoActual = estado == null ? "all" : estado;
        aplicarFiltros();
    }

    public void filtrarPorTexto(String texto) {
        if (isClient) return;
        queryActual = texto == null ? "" : texto;
        aplicarFiltros();
    }

    private void aplicarFiltros() {
        String q = queryActual.trim().toLowerCase(Locale.ROOT);
        listaFiltrada = new ArrayList<>();
        for (Room r : listaOriginal) {
            boolean pasaEstado = estadoActual.equals("all") || r.coincideConFiltro(estadoActual);
            boolean pasaQuery = q.isEmpty()
                    || contiene(r.getTipo(), q)
                    || contiene(r.getNumero(), q)
                    || contiene(r.getName(), q);
            if (pasaEstado && pasaQuery) listaFiltrada.add(r);
        }
        notifyDataSetChanged();
    }

    private static boolean contiene(String valor, String query) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(query);
    }

    /** Reemplaza la lista mostrada (usado con ViewModel + LiveData). */
    public void setItems(List<Room> nuevos) {
        this.listaOriginal = nuevos == null ? new ArrayList<>() : nuevos;
        aplicarFiltros();
    }

    @Override
    public int getItemViewType(int position) {
        return isClient ? TYPE_CLIENT : TYPE_ADMIN;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_CLIENT) {
            View view = inflater.inflate(R.layout.item_room_client, parent, false);
            return new RoomClientViewHolder(view);
        } else {
            View view = inflater.inflate(R.layout.item_room, parent, false);
            return new RoomAdminViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Room room = listaFiltrada.get(position);
        if (holder instanceof RoomAdminViewHolder) {
            RoomAdminViewHolder adminHolder = (RoomAdminViewHolder) holder;
            adminHolder.tvNumero.setText(room.getNumero());
            // Tipo + capacidad y tamaño cuando la habitación los tiene registrados
            adminHolder.tvTipo.setText(room.getAdultos() > 0
                    ? room.getTipo() + " • " + room.getCapacidad() + " • " + room.getArea() + " m²"
                    : room.getTipo());
            adminHolder.tvPrecio.setText(room.getPrecio());
            adminHolder.tvEstado.setText(estadoLabel(room.getEstadoEfectivo()));
            int color = estadoColor(room.getEstadoEfectivo());
            adminHolder.tvEstado.setTextColor(ContextCompat.getColor(adminHolder.itemView.getContext(), color));
        } else if (holder instanceof RoomClientViewHolder) {
            RoomClientViewHolder clientHolder = (RoomClientViewHolder) holder;
            clientHolder.selected.setVisibility(selectedIds != null && selectedIds.contains(room.getId())
                    ? View.VISIBLE : View.GONE);
            ImageLoader.show(clientHolder.photo, room.getImageUrl());
            clientHolder.name.setText(room.getName());
            clientHolder.price.setText(String.format(Locale.US, "S/ %,.2f", room.getPricePerNight()));
            clientHolder.info.setText(room.getBeds() + " • " + (room.getGuests() == 1 ? "1 Adulto" : room.getGuests() + " Adultos"));
        }
        holder.itemView.setOnClickListener(v -> listener.onRoomClick(room));
    }

    private String estadoLabel(String estado) {
        switch (estado) {
            case "available": return "Disponible";
            case "occupied": return "Ocupada";
            case "reserved": return "Reservada";
            case "maintenance": return "Mantenimiento";
            default: return estado;
        }
    }

    private int estadoColor(String estado) {
        switch (estado) {
            case "available": return R.color.hg_green;
            case "occupied": return R.color.hg_orange;
            case "reserved": return R.color.hg_gold_dark;
            case "maintenance": return R.color.hg_red;
            default: return R.color.hg_gray;
        }
    }

    @Override
    public int getItemCount() { return listaFiltrada.size(); }

    static class RoomAdminViewHolder extends RecyclerView.ViewHolder {
        TextView tvNumero, tvTipo, tvPrecio, tvEstado;

        public RoomAdminViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNumero = itemView.findViewById(R.id.tvRoomNumero);
            tvTipo = itemView.findViewById(R.id.tvRoomTipo);
            tvPrecio = itemView.findViewById(R.id.tvRoomPrecio);
            tvEstado = itemView.findViewById(R.id.tvRoomEstado);
        }
    }

    static class RoomClientViewHolder extends RecyclerView.ViewHolder {
        ImageView photo;
        TextView name, price, info, selected;

        RoomClientViewHolder(@NonNull View itemView) {
            super(itemView);
            selected = itemView.findViewById(R.id.tvRoomSelected);
            photo = itemView.findViewById(R.id.imgRoomClient);
            name = itemView.findViewById(R.id.tvRoomNameClient);
            price = itemView.findViewById(R.id.tvRoomPriceClient);
            info = itemView.findViewById(R.id.tvRoomInfoClient);
        }
    }
}
