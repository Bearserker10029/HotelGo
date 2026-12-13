package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.HotelService;

import java.util.List;
import java.util.Locale;

public class HotelServiceAdapter extends RecyclerView.Adapter<HotelServiceAdapter.ServiceViewHolder> {

    public interface OnServiceClickListener {
        void onServiceClick(HotelService service);
    }

    private final List<HotelService> services;
    private final OnServiceClickListener listener;

    public HotelServiceAdapter(List<HotelService> services, OnServiceClickListener listener) {
        this.services = services;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ServiceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_hotel_service, parent, false);
        return new ServiceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ServiceViewHolder holder, int position) {
        HotelService service = services.get(position);
        holder.icon.setImageResource(service.getIconRes());
        holder.name.setText(service.getName());
        holder.description.setText(service.getDescription());

        holder.images.setVisibility(View.GONE); // ya no se usan imágenes: el admin elige un ícono

        if (!service.isAvailable()) {
            // Sigue en la lista del administrador, pero el cliente ya no lo ve ni puede pedirlo
            holder.price.setText("Deshabilitado");
            holder.price.setBackgroundResource(R.drawable.bg_badge_red);
            holder.price.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.hg_red));
        } else if (service.getBadge() != null) {
            holder.price.setText(service.getBadge());
        } else if (service.isPaid()) {
            holder.price.setText(String.format(Locale.US, "S/ %,.2f", service.getPrice()));
            holder.price.setBackgroundResource(R.drawable.bg_badge_gold);
            holder.price.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.hg_gold_dark));
        } else {
            holder.price.setText("Gratis");
            holder.price.setBackgroundResource(R.drawable.bg_badge_green);
            holder.price.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.hg_green));
        }

        holder.itemView.setOnClickListener(v -> listener.onServiceClick(service));
    }

    @Override
    public int getItemCount() {
        return services.size();
    }

    static class ServiceViewHolder extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView name, description, images, price;

        ServiceViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.imgServiceIcon);
            name = itemView.findViewById(R.id.tvServiceName);
            description = itemView.findViewById(R.id.tvServiceDescription);
            images = itemView.findViewById(R.id.tvServiceImages);
            price = itemView.findViewById(R.id.tvServicePrice);
        }
    }
}
