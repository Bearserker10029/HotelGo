package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.AiMessage;
import com.example.hotelgo.model.ChatMessage;
import com.example.hotelgo.model.Hotel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/** Burbujas del chat existente más las tarjetas de hotel que recomienda la IA. */
public class AiChatAdapter extends RecyclerView.Adapter<AiChatAdapter.Holder> {

    public interface Actions {
        void onHotel(Hotel hotel);
        void onSeeAll();
    }

    private static final int SENT = 0;
    private static final int RECEIVED = 1;

    private final List<AiMessage> messages = new ArrayList<>();
    private final IntFunction<Hotel> hotelById;
    private final Actions actions;

    public AiChatAdapter(IntFunction<Hotel> hotelById, Actions actions) {
        this.hotelById = hotelById;
        this.actions = actions;
    }

    public void setMessages(List<AiMessage> list) {
        messages.clear();
        messages.addAll(list);
        notifyDataSetChanged();
    }

    public List<AiMessage> getMessages() { return new ArrayList<>(messages); }

    /** Los ids guardados se vuelven a resolver: un hotel borrado o suspendido ya no se muestra. */
    public static List<Hotel> resolve(List<Integer> ids, IntFunction<Hotel> hotelById) {
        List<Hotel> hotels = new ArrayList<>();
        for (int id : ids) {
            Hotel hotel = hotelById.apply(id);
            if (hotel != null && hotel.isVisibleParaCliente()) hotels.add(hotel);
        }
        return hotels;
    }

    @Override public int getItemViewType(int position) {
        return messages.get(position).isFromClient() ? SENT : RECEIVED;
    }

    @Override public int getItemCount() { return messages.size(); }

    @NonNull @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == SENT ? R.layout.item_chat_sent : R.layout.item_chat_ai;
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(layout, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        AiMessage message = messages.get(position);
        holder.text.setText(message.getText());
        holder.time.setText(new ChatMessage(ChatMessage.FROM_BOT, "", message.getTimestamp()).getTime());
        if (holder.cards == null) return;
        if (holder.sender != null) {
            holder.sender.setText("IA");
            holder.sender.setVisibility(View.VISIBLE);
        }
        List<Hotel> hotels = resolve(message.getHotelIds(), hotelById);
        holder.cards.setVisibility(hotels.isEmpty() ? View.GONE : View.VISIBLE);
        holder.seeAll.setVisibility(hotels.isEmpty() ? View.GONE : View.VISIBLE);
        holder.cards.setAdapter(new HotelAdapter(hotels, R.layout.item_hotel_result, actions::onHotel));
        holder.seeAll.setOnClickListener(v -> actions.onSeeAll());
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView text;
        final TextView time;
        final TextView sender;
        final RecyclerView cards;
        final View seeAll;

        Holder(@NonNull View view) {
            super(view);
            text = view.findViewById(R.id.tvMessage);
            time = view.findViewById(R.id.tvTime);
            sender = view.findViewById(R.id.tvSender);
            cards = view.findViewById(R.id.rvAiHotels);
            seeAll = view.findViewById(R.id.btnAiSeeAll);
            if (cards != null) {
                cards.setLayoutManager(new LinearLayoutManager(view.getContext()));
                cards.setNestedScrollingEnabled(false);
            }
        }
    }
}
