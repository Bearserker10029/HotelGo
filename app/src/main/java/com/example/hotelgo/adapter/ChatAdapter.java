package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.ChatMessage;

import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {

    private final List<ChatMessage> messages;
    private final String viewer;

    /** @param viewer quién mira el chat (ChatMessage.FROM_CLIENT o FROM_HOTEL): sus mensajes van a la derecha. */
    public ChatAdapter(List<ChatMessage> messages, String viewer) {
        this.messages = messages;
        this.viewer = viewer;
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).getTypeFor(viewer);
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == ChatMessage.TYPE_SENT ? R.layout.item_chat_sent : R.layout.item_chat_received;
        View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        ChatMessage message = messages.get(position);
        holder.tvMessage.setText(message.getText());
        holder.tvTime.setText(message.getTime());
        // Lo que responde el asistente virtual se identifica para que nadie lo confunda con una persona
        holder.tvSender.setVisibility(message.isBot() ? View.VISIBLE : View.GONE);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    public void addMessage(ChatMessage message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    /** Mensaje que llegó de Firestore: se inserta según su fecha. Devuelve la posición donde quedó. */
    public int insertMessage(ChatMessage message) {
        int index = messages.size();
        while (index > 0 && messages.get(index - 1).getTimestamp() > message.getTimestamp()) index--;
        messages.add(index, message);
        notifyItemInserted(index);
        return index;
    }

    static class ChatViewHolder extends RecyclerView.ViewHolder {
        TextView tvMessage;
        TextView tvTime;
        TextView tvSender;

        ChatViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSender = itemView.findViewById(R.id.tvSender);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvTime = itemView.findViewById(R.id.tvTime);
        }
    }
}
