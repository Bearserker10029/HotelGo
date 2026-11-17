package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.util.ImageLoader;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.Reservation;

import java.util.List;

public class ReservationAdapter extends RecyclerView.Adapter<ReservationAdapter.ReservationViewHolder> {

    public interface OnReservationClickListener {
        void onReservationClick(Reservation reservation);
    }

    private final List<Reservation> reservations;
    private final OnReservationClickListener listener;
    /** Id de la reserva recién confirmada (se resalta con borde dorado y la etiqueta NUEVA); -1 si ninguna. */
    private final int highlightId;

    public ReservationAdapter(List<Reservation> reservations, OnReservationClickListener listener) {
        this(reservations, listener, -1);
    }

    public ReservationAdapter(List<Reservation> reservations, OnReservationClickListener listener, int highlightId) {
        this.reservations = reservations;
        this.listener = listener;
        this.highlightId = highlightId;
    }

    @NonNull
    @Override
    public ReservationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_reservation, parent, false);
        return new ReservationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReservationViewHolder holder, int position) {
        Reservation reservation = reservations.get(position);
        Hotel hotel = HotelRepository.findById(reservation.getHotelId());
        
        if (hotel == null) {
            holder.photo.setImageResource(R.drawable.bg_photo_rounded_sm);
            holder.hotelName.setText("Hotel no disponible");
        } else {
            ImageLoader.show(holder.photo, hotel.getImageUrl(), hotel.getImageRes());
            holder.hotelName.setText(hotel.getName());
        }
        holder.guests.setText(reservation.getDateRange() + " • " + reservation.getGuests());
        holder.status.setText(reservation.getStatusLabel());

        int badge;
        int color;
        switch (reservation.getStatus()) {
            case Reservation.PENDING:
                badge = R.drawable.bg_badge_gold;
                color = R.color.hg_gold_dark;
                break;
            case Reservation.COMPLETED:
                badge = R.drawable.bg_badge_blue;
                color = R.color.hg_blue;
                break;
            case Reservation.CANCELLED:
                badge = R.drawable.bg_badge_red;
                color = R.color.hg_red;
                break;
            default:
                badge = R.drawable.bg_badge_green;
                color = R.color.hg_green;
                break;
        }
        holder.status.setBackgroundResource(badge);
        holder.status.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), color));
        
        // Las vistas se reciclan: siempre se fija el estado normal o el resaltado
        boolean isNew = reservation.getId() == highlightId;
        holder.newBadge.setVisibility(isNew ? View.VISIBLE : View.GONE);
        CardView card = (CardView) holder.itemView;
        card.setCardBackgroundColor(ContextCompat.getColor(card.getContext(),
                isNew ? R.color.hg_cream_chip : android.R.color.white));
        card.setForeground(isNew ? ContextCompat.getDrawable(card.getContext(), R.drawable.bg_card_new_stroke) : null);

        holder.itemView.setOnClickListener(v -> listener.onReservationClick(reservation));
    }

    @Override
    public int getItemCount() {
        return reservations.size();
    }

    static class ReservationViewHolder extends RecyclerView.ViewHolder {
        ImageView photo;
        TextView hotelName, status, guests, newBadge;

        ReservationViewHolder(@NonNull View itemView) {
            super(itemView);
            newBadge = itemView.findViewById(R.id.tvResNew);
            photo = itemView.findViewById(R.id.imgResHotel);
            hotelName = itemView.findViewById(R.id.tvResHotelName);
            status = itemView.findViewById(R.id.tvResStatus);
            guests = itemView.findViewById(R.id.tvResGuests);
        }
    }
}
