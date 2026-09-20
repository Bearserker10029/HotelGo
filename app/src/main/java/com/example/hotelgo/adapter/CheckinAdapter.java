package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.CheckinGuest;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter de los RecyclerViews de llegadas / salidas del control diario admin.
 * Al confirmar, la tarjeta queda atenuada con el botón en "✓ Registrado".
 */
public class CheckinAdapter extends RecyclerView.Adapter<CheckinAdapter.CheckinViewHolder> {

    public interface OnGuestActionListener {
        void onConfirmClick(CheckinGuest guest);
    }

    private List<CheckinGuest> items = new ArrayList<>();
    private final OnGuestActionListener listener;

    public CheckinAdapter(OnGuestActionListener listener) {
        this.listener = listener;
    }

    public void setItems(List<CheckinGuest> nuevos) {
        this.items = nuevos == null ? new ArrayList<>() : new ArrayList<>(nuevos);
        notifyDataSetChanged();
    }

    public static class CheckinViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvDetalle, btnAccion;
        View card;

        public CheckinViewHolder(@NonNull View itemView) {
            super(itemView);
            card = itemView;
            tvNombre = itemView.findViewById(R.id.tvCheckinNombre);
            tvDetalle = itemView.findViewById(R.id.tvCheckinDetalle);
            btnAccion = itemView.findViewById(R.id.btnCheckinAction);
        }
    }

    @NonNull
    @Override
    public CheckinViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_checkin_guest, parent, false);
        return new CheckinViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CheckinViewHolder holder, int position) {
        CheckinGuest guest = items.get(position);
        Context context = holder.itemView.getContext();

        holder.tvNombre.setText(guest.getNombre());
        holder.tvDetalle.setText(guest.getDetalle());

        boolean esCheckin = CheckinGuest.TIPO_CHECKIN.equals(guest.getTipo());
        holder.btnAccion.setText(esCheckin ? "Check-in" : "Check-out");
        holder.btnAccion.setBackgroundResource(
                esCheckin ? R.drawable.bg_btn_green : R.drawable.bg_btn_orange);

        if (guest.isRegistrado()) {
            holder.card.setAlpha(0.5f);
            holder.btnAccion.setText("✓ Registrado");
            holder.btnAccion.setEnabled(false);
            holder.btnAccion.setOnClickListener(null);
        } else {
            holder.card.setAlpha(1f);
            holder.btnAccion.setEnabled(true);
            holder.btnAccion.setOnClickListener(v -> listener.onConfirmClick(guest));
        }
    }

    @Override
    public int getItemCount() { return items.size(); }
}
