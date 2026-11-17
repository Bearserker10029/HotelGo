package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.util.ImageLoader;
import com.example.hotelgo.model.Room;

import java.util.List;
import java.util.Locale;

public class RoomPreviewAdapter extends RecyclerView.Adapter<RoomPreviewAdapter.PreviewViewHolder> {

    public interface OnRoomClickListener {
        void onRoomClick(Room room);
    }

    private final List<Room> rooms;
    private final OnRoomClickListener listener;

    public RoomPreviewAdapter(List<Room> rooms, OnRoomClickListener listener) {
        this.rooms = rooms;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PreviewViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_room_preview, parent, false);
        return new PreviewViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PreviewViewHolder holder, int position) {
        Room room = rooms.get(position);
        ImageLoader.show(holder.photo, room.getImageUrl(), room.getImageRes());
        holder.name.setText(room.getName());
        holder.price.setText(String.format(Locale.US, "S/ %,.2f", room.getPricePerNight()));
        
        holder.itemView.setOnClickListener(v -> listener.onRoomClick(room));
    }

    @Override
    public int getItemCount() {
        return rooms.size();
    }

    static class PreviewViewHolder extends RecyclerView.ViewHolder {
        ImageView photo;
        TextView name, price;

        PreviewViewHolder(@NonNull View itemView) {
            super(itemView);
            photo = itemView.findViewById(R.id.imgRoomPreview);
            name = itemView.findViewById(R.id.tvRoomNamePreview);
            price = itemView.findViewById(R.id.tvRoomPricePreview);
        }
    }
}
