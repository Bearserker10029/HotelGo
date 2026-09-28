package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.SuperadminReservation;

import java.util.List;

public class SuperadminReservationAdapter extends RecyclerView.Adapter<SuperadminReservationAdapter.ReservationViewHolder> {

    public interface OnReservationClickListener {
        void onReservationClick(SuperadminReservation reservation);
    }

    private final List<SuperadminReservation> lista;
    private final Context context;
    private final OnReservationClickListener listener;

    public SuperadminReservationAdapter(List<SuperadminReservation> lista, Context context, OnReservationClickListener listener) {
        this.lista = lista;
        this.context = context;
        this.listener = listener;
    }

    public class ReservationViewHolder extends RecyclerView.ViewHolder {
        TextView tvGuest, tvStatus, tvCode, tvDates, tvRoom;
        View viewDot;

        public ReservationViewHolder(@NonNull View itemView) {
            super(itemView);
            tvGuest = itemView.findViewById(R.id.tvResGuest);
            tvStatus = itemView.findViewById(R.id.tvResStatus);
            tvCode = itemView.findViewById(R.id.tvResCode);
            tvDates = itemView.findViewById(R.id.tvResDates);
            tvRoom = itemView.findViewById(R.id.tvResRoom);
            viewDot = itemView.findViewById(R.id.viewResDot);
        }
    }

    @NonNull
    @Override
    public ReservationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_superadmin_reservation, parent, false);
        return new ReservationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReservationViewHolder holder, int position) {
        SuperadminReservation res = lista.get(position);
        holder.tvGuest.setText(res.getGuestName());
        holder.tvStatus.setText(res.getStatus());
        holder.tvCode.setText(res.getReservationCode());
        holder.tvDates.setText(res.getDates());
        holder.tvRoom.setText(res.getRoomType());

        // Asignar el color del círculo según el estado
        int dotResId;
        switch (res.getStatusCode()) {
            case SuperadminReservation.STATUS_CONFIRMED: dotResId = R.drawable.bg_dot_green; break;
            case SuperadminReservation.STATUS_PENDING:   dotResId = R.drawable.bg_dot_gold; break;
            case SuperadminReservation.STATUS_CANCELLED: dotResId = R.drawable.bg_dot_solid_red; break;
            default:                                     dotResId = R.drawable.bg_dot_gray; break;
        }
        holder.viewDot.setBackgroundResource(dotResId);

        holder.itemView.setOnClickListener(v -> listener.onReservationClick(res));
    }

    @Override
    public int getItemCount() { return lista.size(); }
}