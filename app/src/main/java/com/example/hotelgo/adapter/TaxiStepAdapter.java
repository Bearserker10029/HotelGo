package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.TaxiStep;

import java.util.List;

/** Línea de tiempo del servicio de taxi; marca los pasos ya cumplidos y el paso actual. */
public class TaxiStepAdapter extends RecyclerView.Adapter<TaxiStepAdapter.StepViewHolder> {

    private final List<TaxiStep> steps;
    private int currentStep = 0;
    private boolean finished = false;

    public TaxiStepAdapter(List<TaxiStep> steps) {
        this.steps = steps;
    }

    public void setProgress(int currentStep, boolean finished) {
        this.currentStep = currentStep;
        this.finished = finished;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public StepViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_taxi_step, parent, false);
        return new StepViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StepViewHolder holder, int position) {
        TaxiStep step = steps.get(position);
        holder.title.setText(step.getTitle());
        holder.subtitle.setText(step.getDescription());

        int dot;
        int titleColor;
        if (position < currentStep) {
            dot = R.drawable.bg_step_dot_done;
            titleColor = R.color.hg_ink;
        } else if (position == currentStep) {
            dot = finished ? R.drawable.bg_step_dot_done : R.drawable.bg_step_dot_current;
            titleColor = R.color.hg_gold_dark;
        } else {
            dot = R.drawable.bg_step_dot_pending;
            titleColor = R.color.hg_gray;
        }
        holder.dot.setBackgroundResource(dot);
        holder.title.setTextColor(color(holder, titleColor));
        holder.line.setBackgroundColor(color(holder, position < currentStep ? R.color.hg_gold : R.color.hg_border));
        holder.line.setVisibility(position == getItemCount() - 1 ? View.INVISIBLE : View.VISIBLE);
    }

    @Override
    public int getItemCount() {
        return steps.size();
    }

    private static int color(StepViewHolder holder, @ColorRes int res) {
        return ContextCompat.getColor(holder.itemView.getContext(), res);
    }

    static class StepViewHolder extends RecyclerView.ViewHolder {
        final View dot;
        final View line;
        final TextView title;
        final TextView subtitle;

        StepViewHolder(@NonNull View itemView) {
            super(itemView);
            dot = itemView.findViewById(R.id.stepDot);
            line = itemView.findViewById(R.id.stepLine);
            title = itemView.findViewById(R.id.stepTitle);
            subtitle = itemView.findViewById(R.id.stepSubtitle);
        }
    }
}
