package com.example.hotelgo.adapter;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.HotelPhoto;

import java.util.List;

public class HotelPhotoAdapter extends RecyclerView.Adapter<HotelPhotoAdapter.PhotoViewHolder> {

    public interface OnDeleteListener {
        void onDelete(HotelPhoto photo);
    }

    private final List<HotelPhoto> photos;
    private final OnDeleteListener onDelete;

    public HotelPhotoAdapter(List<HotelPhoto> photos, OnDeleteListener onDelete) {
        this.photos = photos;
        this.onDelete = onDelete;
    }

    @NonNull
    @Override
    public PhotoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_hotel_photo, parent, false);
        return new PhotoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PhotoViewHolder holder, int position) {
        HotelPhoto photo = photos.get(position);
        if (photo.isLocal()) {
            holder.image.setImageURI(Uri.parse(photo.getUri()));
        } else {
            holder.image.setImageResource(photo.getResId());
        }
        holder.caption.setText(photo.getCaption());
        holder.delete.setOnClickListener(v -> onDelete.onDelete(photo));
    }

    @Override
    public int getItemCount() {
        return photos.size();
    }

    static class PhotoViewHolder extends RecyclerView.ViewHolder {
        ImageView image;
        TextView caption;
        View delete;

        PhotoViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.imgPhoto);
            caption = itemView.findViewById(R.id.tvPhotoCaption);
            delete = itemView.findViewById(R.id.btnDeletePhoto);
        }
    }
}
