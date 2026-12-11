package com.example.hotelgo.adapter;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.client.ClientActivity;
import com.example.hotelgo.data.ChatRepository;
import com.example.hotelgo.firestore.ChatDto;
import com.example.hotelgo.model.ChatMessage;
import com.example.hotelgo.model.Reservation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Conversaciones recientes del cliente, desacopladas del modelo Booking usado por el admin. */
public class ClientConversationAdapter extends RecyclerView.Adapter<ClientConversationAdapter.ConversationViewHolder> {

    public interface OnConversationClickListener {
        void onConversationClick(Entry entry);
    }

    public static final class Entry {
        public final String code;
        public final String hotelName;
        public final Reservation reservation;
        public final ChatDto resumen;

        public Entry(String code, String hotelName, Reservation reservation, ChatDto resumen) {
            this.code = code;
            this.hotelName = hotelName;
            this.reservation = reservation;
            this.resumen = resumen;
        }
    }

    private final OnConversationClickListener listener;
    private final SharedPreferences prefs;
    private List<Entry> entries = new ArrayList<>();

    public ClientConversationAdapter(Context context, OnConversationClickListener listener) {
        this.listener = listener;
        this.prefs = context.getSharedPreferences(ClientActivity.PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void setItems(List<Entry> nuevos) {
        entries = nuevos == null ? new ArrayList<>() : new ArrayList<>(nuevos);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ConversationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_conversation, parent, false);
        return new ConversationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ConversationViewHolder holder, int position) {
        Entry entry = entries.get(position);
        holder.initials.setText(initials(entry.hotelName));
        holder.hotel.setText(entry.hotelName);
        holder.reservation.setText(entry.reservation.getStatusLabel() + " • " + entry.code);
        holder.attention.setVisibility(View.GONE);

        ChatMessage last = ChatRepository.getLastMessage(entry.code);
        ChatDto resumen = entry.resumen;
        if (resumen != null && resumen.getUltimoMensaje() != null
                && (last == null || resumen.getActualizadoEn() >= last.getTimestamp())) {
            last = new ChatMessage(resumen.getUltimoEmisor(), resumen.getUltimoMensaje(),
                    resumen.getActualizadoEn());
        }

        if (last == null) {
            holder.last.setText("Sin mensajes aún");
            holder.last.setTypeface(null, Typeface.NORMAL);
            holder.time.setText("");
            holder.unread.setVisibility(View.GONE);
        } else {
            String prefix = ChatMessage.FROM_CLIENT.equals(last.getSender()) ? "Tú: "
                    : last.isBot() ? "Asistente: " : "";
            holder.last.setText(prefix + last.getText());
            holder.time.setText(last.getTime());
            long leido = prefs.getLong("chat_leido_" + entry.code, 0L);
            boolean noLeido = !ChatMessage.FROM_CLIENT.equals(last.getSender())
                    && last.getTimestamp() > leido;
            holder.unread.setVisibility(noLeido ? View.VISIBLE : View.GONE);
            holder.last.setTypeface(null, noLeido ? Typeface.BOLD : Typeface.NORMAL);
        }

        holder.itemView.setOnClickListener(v -> listener.onConversationClick(entry));
    }

    private static String initials(String name) {
        if (name == null || name.trim().isEmpty()) return "H";
        String[] parts = name.trim().split("\\s+");
        String value = parts[0].substring(0, 1);
        if (parts.length > 1 && !parts[1].isEmpty()) value += parts[1].substring(0, 1);
        return value.toUpperCase(Locale.ROOT);
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    static class ConversationViewHolder extends RecyclerView.ViewHolder {
        final TextView initials;
        final TextView hotel;
        final TextView time;
        final TextView reservation;
        final TextView last;
        final TextView attention;
        final View unread;

        ConversationViewHolder(@NonNull View itemView) {
            super(itemView);
            initials = itemView.findViewById(R.id.tvConvInitials);
            hotel = itemView.findViewById(R.id.tvConvGuest);
            time = itemView.findViewById(R.id.tvConvTime);
            reservation = itemView.findViewById(R.id.tvConvRoom);
            last = itemView.findViewById(R.id.tvConvLast);
            attention = itemView.findViewById(R.id.tvConvAttention);
            unread = itemView.findViewById(R.id.convUnreadDot);
        }
    }
}
