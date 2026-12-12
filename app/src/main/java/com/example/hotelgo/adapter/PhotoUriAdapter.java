package com.example.hotelgo.adapter;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;

import java.util.List;

/** Preview horizontal de fotos locales (URIs) seleccionadas en el wizard de habitación. */
public class PhotoUriAdapter extends RecyclerView.Adapter<PhotoUriAdapter.PhotoViewHolder> {

    public interface OnRemoveClickListener {
        void onRemove(int position);
    }

    private final List<Uri> fotos;
    private final OnRemoveClickListener listener;

    public PhotoUriAdapter(List<Uri> fotos, OnRemoveClickListener listener) {
        this.fotos = fotos;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PhotoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View item = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_photo, parent, false);
        return new PhotoViewHolder(item);
    }

    @Override
    public void onBindViewHolder(@NonNull PhotoViewHolder holder, int position) {
        // Fotos locales del dispositivo: se pintan directamente desde el URI
        Uri foto = fotos.get(position);
        if ("https".equals(foto.getScheme())) { // ya subida a Firebase Storage
            com.example.hotelgo.util.ImageLoader.show(holder.image, foto.toString());
        } else {
            holder.image.setImageURI(foto);
        }
        holder.remove.setOnClickListener(v -> listener.onRemove(holder.getAdapterPosition()));
    }

    @Override
    public int getItemCount() {
        return fotos.size();
    }

    static class PhotoViewHolder extends RecyclerView.ViewHolder {
        final ImageView image;
        final ImageView remove;

        PhotoViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.imgPhoto);
            remove = itemView.findViewById(R.id.btnRemovePhoto);
        }
    }
}
