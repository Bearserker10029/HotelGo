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
import com.example.hotelgo.model.TaxiService;
import com.example.hotelgo.util.ImageLoader;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class TripAdapter extends RecyclerView.Adapter<TripAdapter.TripViewHolder> {
    public interface OnAcceptClickListener { void onAccept(TaxiService trip); }
    private final List<TaxiService> lista;
    private final Context context;
    private final OnAcceptClickListener listener;
    public TripAdapter(List<TaxiService> lista, Context context, OnAcceptClickListener listener) {
        this.lista = lista; this.context = context; this.listener = listener;
    }
    public class TripViewHolder extends RecyclerView.ViewHolder {
        TextView tvPasajero, tvRef, tvPrecio, tvOrigen, tvDestino, tvDistancia, btnAceptar, schedule, party;
        ImageView avatar;
        public TripViewHolder(@NonNull View itemView) {
            super(itemView);
            tvPasajero = itemView.findViewById(R.id.tvPassengerName);
            tvRef = itemView.findViewById(R.id.tvRef); tvPrecio = itemView.findViewById(R.id.tvPrice);
            tvOrigen = itemView.findViewById(R.id.tvOrigin); tvDestino = itemView.findViewById(R.id.tvDestination);
            tvDistancia = itemView.findViewById(R.id.tvDistanceTime); btnAceptar = itemView.findViewById(R.id.btnAcceptTrip);
            schedule = itemView.findViewById(R.id.tvTripSchedule); party = itemView.findViewById(R.id.tvTripParty);
            avatar = itemView.findViewById(R.id.ivAvatar);
        }
    }
    @NonNull @Override public TripViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new TripViewHolder(LayoutInflater.from(context).inflate(R.layout.item_trip_available_mock, parent, false));
    }
    @Override public void onBindViewHolder(@NonNull TripViewHolder holder, int position) {
        TaxiService trip = lista.get(position);
        holder.tvPasajero.setText(trip.getGuestName() != null ? trip.getGuestName() : "Huésped");
        holder.tvRef.setText("Ref: " + trip.getCode());
        holder.tvPrecio.setText(trip.getAmount() > 0 ? String.format(Locale.US, "S/ %.2f", trip.getAmount()) : "Según hotel");
        holder.tvOrigen.setText(trip.getHotel().getName()); holder.tvDestino.setText(trip.getAirport().getName());
        holder.tvDistancia.setText(trip.getAirport().getDistance());
        holder.schedule.setText(formatSchedule(trip.getScheduledAt()));
        holder.party.setText(trip.partyLabel());
        ImageLoader.load(holder.avatar, trip.getGuestPhotoUrl(), R.drawable.ic_person);
        holder.btnAceptar.setOnClickListener(v -> listener.onAccept(trip));
    }
    public static String formatSchedule(String iso) {
        if (iso == null || iso.trim().isEmpty()) return "Horario por confirmar";
        try {
            return LocalDateTime.parse(iso).format(DateTimeFormatter.ofPattern("dd/MM/yyyy • HH:mm", Locale.US));
        } catch (Exception e) { return iso.replace('T', ' '); }
    }
    @Override public int getItemCount() { return lista.size(); }
}
