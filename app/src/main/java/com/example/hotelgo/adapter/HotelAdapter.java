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
import com.example.hotelgo.client.fragments.HotelDetailFragment;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Hotel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HotelAdapter extends RecyclerView.Adapter<HotelAdapter.HotelViewHolder> {

    public interface OnHotelClickListener {
        void onHotelClick(Hotel hotel);
    }

    private final List<Hotel> hotels = new ArrayList<>();
    private final int layoutRes;
    private final OnHotelClickListener listener;

    public HotelAdapter(List<Hotel> hotels, int layoutRes, OnHotelClickListener listener) {
        this.hotels.addAll(hotels);
        this.layoutRes = layoutRes;
        this.listener = listener;
    }

    private OnHotelClickListener longClick;

    /** Acción opcional al mantener presionado un hotel (p. ej. quitarlo de favoritos). */
    public void setOnHotelLongClick(OnHotelClickListener listener) {
        this.longClick = listener;
    }

    /** Reemplaza la lista mostrada (buscador y filtros). */
    public void setItems(List<Hotel> nuevos) {
        hotels.clear();
        hotels.addAll(nuevos);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HotelViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(layoutRes, parent, false);
        return new HotelViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HotelViewHolder holder, int position) {
        Hotel hotel = hotels.get(position);
        holder.name.setText(hotel.getName());
        holder.rating.setText(String.format(Locale.US, "%.1f", hotel.getRating()));
        ImageLoader.show(holder.image, hotel.getImageUrl(), ImageLoader.MAX_PX_GRANDE);
        if (holder.address != null) holder.address.setText(hotel.getAddress());
        if (holder.priceRange != null) {
            holder.priceRange.setText(HotelDetailFragment.priceRange(RoomRepository.getRooms(hotel.getId())));
        }
        holder.itemView.setOnClickListener(v -> listener.onHotelClick(hotel));
        holder.itemView.setOnLongClickListener(longClick == null ? null : v -> {
            longClick.onHotelClick(hotel);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return hotels.size();
    }

    static class HotelViewHolder extends RecyclerView.ViewHolder {
        ImageView image;
        TextView name;
        TextView rating;
        TextView address;
        TextView priceRange;

        HotelViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.imgHotel);
            name = itemView.findViewById(R.id.tvHotelName);
            rating = itemView.findViewById(R.id.tvRating);
            address = itemView.findViewById(R.id.tvHotelAddress);
            priceRange = itemView.findViewById(R.id.tvHotelPriceRange);
        }
    }
}
