package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Review;
import com.example.hotelgo.util.ImageLoader;

import java.util.List;

public class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.ReviewViewHolder> {

    private final List<Review> reviews;

    public ReviewAdapter(List<Review> reviews) {
        this.reviews = reviews;
    }

    @NonNull
    @Override
    public ReviewViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_review, parent, false);
        return new ReviewViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReviewViewHolder holder, int position) {
        Review review = reviews.get(position);
        holder.initials.setText(review.getInitials());
        holder.author.setText(review.getAuthor());
        holder.stay.setText(review.getStay());
        holder.date.setText(review.getDate());
        holder.rating.setRating(review.getRating());
        holder.comment.setText(review.getComment());

        boolean hasPhoto = review.getPhoto() != null && !review.getPhoto().isEmpty();
        holder.photo.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
        if (hasPhoto) ImageLoader.show(holder.photo, review.getPhoto(), ImageLoader.MAX_PX_GRANDE);
        boolean hasReply = review.getHotelReply() != null && !review.getHotelReply().trim().isEmpty();
        holder.replyBox.setVisibility(hasReply ? View.VISIBLE : View.GONE);
        if (hasReply) holder.reply.setText(review.getHotelReply());
    }

    @Override
    public int getItemCount() {
        return reviews.size();
    }

    static class ReviewViewHolder extends RecyclerView.ViewHolder {
        TextView initials, author, stay, date, comment, reply;
        RatingBar rating;
        ImageView photo;
        View replyBox;

        ReviewViewHolder(@NonNull View itemView) {
            super(itemView);
            initials = itemView.findViewById(R.id.tvReviewInitials);
            author = itemView.findViewById(R.id.tvReviewAuthor);
            stay = itemView.findViewById(R.id.tvReviewStay);
            date = itemView.findViewById(R.id.tvReviewDate);
            rating = itemView.findViewById(R.id.ratingReview);
            comment = itemView.findViewById(R.id.tvReviewComment);
            photo = itemView.findViewById(R.id.imgReviewPhoto);
            replyBox = itemView.findViewById(R.id.boxHotelReply);
            reply = itemView.findViewById(R.id.tvHotelReply);
        }
    }
}
