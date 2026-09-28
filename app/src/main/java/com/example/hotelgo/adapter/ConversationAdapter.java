package com.example.hotelgo.adapter;

import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.data.ChatRepository;
import com.example.hotelgo.model.Booking;
import com.example.hotelgo.model.ChatMessage;

import java.util.List;

/** Conversaciones del hotel con clientes que tienen reserva activa. */
public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.ConversationViewHolder> {

    public interface OnConversationClickListener {
        void onConversationClick(Booking booking);
    }

    private final List<Booking> bookings;
    private final OnConversationClickListener listener;

    public ConversationAdapter(List<Booking> bookings, OnConversationClickListener listener) {
        this.bookings = bookings;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ConversationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_conversation, parent, false);
        return new ConversationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ConversationViewHolder holder, int position) {
        Booking booking = bookings.get(position);
        String[] parts = booking.getHuesped().split(" ");
        holder.initials.setText((parts[0].substring(0, 1) + (parts.length > 1 ? parts[1].substring(0, 1) : "")).toUpperCase());
        holder.guest.setText(booking.getHuesped());
        holder.room.setText(booking.getHabitacion() + " • " + booking.getCodigo());

        ChatMessage last = ChatRepository.getLastMessage(booking.getCodigo());
        if (last == null) {
            holder.last.setText("Sin mensajes aún");
            holder.time.setText("");
            holder.unread.setVisibility(View.GONE);
            holder.last.setTypeface(null, Typeface.NORMAL);
        } else {
            // "Pendiente de respuesta" cuando el último mensaje es del cliente
            boolean awaitingReply = ChatMessage.FROM_CLIENT.equals(last.getSender());
            holder.last.setText((awaitingReply ? "" : "Tú: ") + last.getText());
            holder.time.setText(last.getTime());
            holder.unread.setVisibility(awaitingReply ? View.VISIBLE : View.GONE);
            holder.last.setTypeface(null, awaitingReply ? Typeface.BOLD : Typeface.NORMAL);
        }

        holder.itemView.setOnClickListener(v -> listener.onConversationClick(booking));
    }

    @Override
    public int getItemCount() {
        return bookings.size();
    }

    static class ConversationViewHolder extends RecyclerView.ViewHolder {
        TextView initials, guest, time, room, last;
        View unread;

        ConversationViewHolder(@NonNull View itemView) {
            super(itemView);
            initials = itemView.findViewById(R.id.tvConvInitials);
            guest = itemView.findViewById(R.id.tvConvGuest);
            time = itemView.findViewById(R.id.tvConvTime);
            room = itemView.findViewById(R.id.tvConvRoom);
            last = itemView.findViewById(R.id.tvConvLast);
            unread = itemView.findViewById(R.id.convUnreadDot);
        }
    }
}
