package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;

/** Barras de porcentaje por estrellas (5 → 1). {@code percents[i]} corresponde a i + 1 estrellas. */
public class RatingDistributionAdapter
        extends RecyclerView.Adapter<RatingDistributionAdapter.DistributionViewHolder> {

    private final int[] percents;

    public RatingDistributionAdapter(int[] percents) {
        this.percents = percents;
    }

    @NonNull
    @Override
    public DistributionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_rating_distribution, parent, false);
        return new DistributionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DistributionViewHolder holder, int position) {
        int stars = percents.length - position;
        int percent = percents[stars - 1];
        holder.stars.setText(String.valueOf(stars));
        holder.progress.setProgress(percent);
        holder.percent.setText(percent + "%");
    }

    @Override
    public int getItemCount() {
        return percents.length;
    }

    static class DistributionViewHolder extends RecyclerView.ViewHolder {
        final TextView stars;
        final ProgressBar progress;
        final TextView percent;

        DistributionViewHolder(@NonNull View itemView) {
            super(itemView);
            stars = itemView.findViewById(R.id.tvStars);
            progress = itemView.findViewById(R.id.progressStars);
            percent = itemView.findViewById(R.id.tvPercent);
        }
    }
}
