package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.NearbyPlace;

import java.util.List;

public class NearbyPlaceAdapter extends RecyclerView.Adapter<NearbyPlaceAdapter.PlaceViewHolder> {

    public interface OnDeleteListener {
        void onDelete(NearbyPlace place);
    }

    private final List<NearbyPlace> places;
    private final OnDeleteListener onDelete;

    public NearbyPlaceAdapter(List<NearbyPlace> places, OnDeleteListener onDelete) {
        this.places = places;
        this.onDelete = onDelete;
    }

    @NonNull
    @Override
    public PlaceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_nearby_place, parent, false);
        return new PlaceViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PlaceViewHolder holder, int position) {
        NearbyPlace place = places.get(position);
        holder.name.setText(place.getName());
        holder.description.setText(place.getDescription());
        holder.distance.setText(place.getDistance());
        // Sin onDelete (vista del cliente, por ejemplo) no hay nada que borrar: se oculta el botón
        holder.delete.setVisibility(onDelete != null ? View.VISIBLE : View.GONE);
        holder.delete.setOnClickListener(onDelete != null ? v -> onDelete.onDelete(place) : null);
    }

    @Override
    public int getItemCount() {
        return places.size();
    }

    static class PlaceViewHolder extends RecyclerView.ViewHolder {
        TextView name, description, distance;
        View delete;

        PlaceViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tvPlaceName);
            description = itemView.findViewById(R.id.tvPlaceDescription);
            distance = itemView.findViewById(R.id.tvPlaceDistance);
            delete = itemView.findViewById(R.id.btnDeletePlace);
        }
    }
}
