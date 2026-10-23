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

import java.util.List;

/**
 * Timeline vertical de estados (punto + línea + título + fecha) usado en el
 * detalle de reserva del administrador.
 */
public class TimelineAdapter extends RecyclerView.Adapter<TimelineAdapter.StepViewHolder> {

    /** Paso de un timeline: título, fecha/detalles y si ya ocurrió o está pendiente. */
    public static class TimelineStep {
        public final String titulo;
        public final String fecha;
        public final boolean completado;

        public TimelineStep(String titulo, String fecha, boolean completado) {
            this.titulo = titulo;
            this.fecha = fecha;
            this.completado = completado;
        }
    }

    private final List<TimelineStep> steps;

    public TimelineAdapter(List<TimelineStep> steps) {
        this.steps = steps;
    }

    @NonNull
    @Override
    public StepViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_admin_timeline, parent, false);
        return new StepViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull StepViewHolder holder, int position) {
        TimelineStep step = steps.get(position);
        holder.titulo.setText(step.titulo);
        holder.fecha.setText(step.fecha);
        holder.fecha.setVisibility(step.fecha == null || step.fecha.isEmpty() ? View.GONE : View.VISIBLE);

        @ColorRes int pointColor = step.completado ? R.color.hg_green : R.color.hg_gray;
        holder.punto.getBackground().setTint(ContextCompat.getColor(holder.punto.getContext(), pointColor));

        // La línea vertical del último paso no continúa hacia abajo
        holder.linea.setVisibility(position == getItemCount() - 1 ? View.INVISIBLE : View.VISIBLE);
        holder.linea.getBackground().setTint(ContextCompat.getColor(holder.linea.getContext(),
                position < ultimoCompletadoIndex() ? R.color.hg_green : R.color.hg_divider));

        holder.titulo.setTextColor(ContextCompat.getColor(holder.titulo.getContext(),
                step.completado ? R.color.hg_ink : R.color.hg_gray));
    }

    /** Índice del último paso completado (para pintar la línea de progreso). */
    private int ultimoCompletadoIndex() {
        int last = -1;
        for (int i = 0; i < steps.size(); i++) {
            if (steps.get(i).completado) last = i;
        }
        return last;
    }

    @Override
    public int getItemCount() {
        return steps.size();
    }

    static class StepViewHolder extends RecyclerView.ViewHolder {
        View punto, linea;
        TextView titulo, fecha;

        StepViewHolder(@NonNull View itemView) {
            super(itemView);
            punto = itemView.findViewById(R.id.timelinePoint);
            linea = itemView.findViewById(R.id.timelineLine);
            titulo = itemView.findViewById(R.id.timelineTitle);
            fecha = itemView.findViewById(R.id.timelineDate);
        }
    }
}
