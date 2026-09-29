package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.DriverReview;

import java.util.List;

public class DriverReviewAdapter extends RecyclerView.Adapter<DriverReviewAdapter.ViewHolder> {

    private final List<DriverReview> lista;

    public DriverReviewAdapter(List<DriverReview> lista) {
        this.lista = lista;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvInitial, tvName, tvDate, tvComment, tvTrip;
        LinearLayout llStars;

        public ViewHolder(@NonNull View v) {
            super(v);
            tvInitial = v.findViewById(R.id.tvReviewInitial);
            tvName    = v.findViewById(R.id.tvReviewName);
            tvDate    = v.findViewById(R.id.tvReviewDate);
            tvComment = v.findViewById(R.id.tvReviewComment);
            tvTrip    = v.findViewById(R.id.tvReviewTrip);
            llStars   = v.findViewById(R.id.llReviewStars);
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_driver_review, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int pos) {
        DriverReview r = lista.get(pos);

        h.tvInitial.setText(String.valueOf(r.getPassengerName().charAt(0)));
        h.tvName.setText(r.getPassengerName());
        h.tvDate.setText(r.getDate());
        h.tvComment.setText(r.getComment());
        h.tvTrip.setText(r.getTripCode() + " · " + r.getDestination());

        // Pintar estrellas dinámicamente
        h.llStars.removeAllViews();
        for (int i = 1; i <= 5; i++) {
            ImageView star = new ImageView(h.itemView.getContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    (int) (14 * h.itemView.getContext().getResources().getDisplayMetrics().density),
                    (int) (14 * h.itemView.getContext().getResources().getDisplayMetrics().density));
            lp.setMarginEnd((int) (2 * h.itemView.getContext().getResources().getDisplayMetrics().density));
            star.setLayoutParams(lp);
            star.setImageResource(R.drawable.ic_star);
            star.setColorFilter(h.itemView.getContext().getColor(
                    i <= r.getRating() ? R.color.hg_gold_light : R.color.hg_border));
            h.llStars.addView(star);
        }
    }

    @Override
    public int getItemCount() { return lista.size(); }
}
