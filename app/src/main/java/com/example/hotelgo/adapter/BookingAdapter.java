package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.Booking;

import java.util.ArrayList;
import java.util.List;

public class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.BookingViewHolder> {

    public interface OnBookingClickListener {
        void onBookingClick(Booking booking);

        void onCallClick(Booking booking);
    }

    private List<Booking> listaOriginal;
    private List<Booking> listaFiltrada;
    private final Context context;
    private final OnBookingClickListener listener;

    public BookingAdapter(List<Booking> lista, Context context, OnBookingClickListener listener) {
        this.listaOriginal = lista;
        this.listaFiltrada = new ArrayList<>(lista);
        this.context = context;
        this.listener = listener;
    }

    public void filtrar(String estado) {
        listaFiltrada = new ArrayList<>();
        for (Booking b : listaOriginal) {
            if (estado.equals("all") || b.getEstado().equals(estado)) {
                listaFiltrada.add(b);
            }
        }
        notifyDataSetChanged();
    }

    /** Reemplaza la lista mostrada (usado con ViewModel + LiveData). */
    public void setItems(List<Booking> nuevos) {
        this.listaOriginal = nuevos == null ? new ArrayList<>() : nuevos;
        this.listaFiltrada = new ArrayList<>(this.listaOriginal);
        notifyDataSetChanged();
    }

    public class BookingViewHolder extends RecyclerView.ViewHolder {
        TextView tvHuesped, tvHabitacion, tvFechas, tvEstado;
        View btnCall, btnDetails;

        public BookingViewHolder(@NonNull View itemView) {
            super(itemView);
            tvHuesped = itemView.findViewById(R.id.tvBookingHuesped);
            tvHabitacion = itemView.findViewById(R.id.tvBookingHabitacion);
            tvFechas = itemView.findViewById(R.id.tvBookingFechas);
            tvEstado = itemView.findViewById(R.id.tvBookingEstado);
            btnCall = itemView.findViewById(R.id.btnBookingCall);
            btnDetails = itemView.findViewById(R.id.btnBookingDetails);
        }
    }

    @NonNull
    @Override
    public BookingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_booking, parent, false);
        return new BookingViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BookingViewHolder holder, int position) {
        Booking b = listaFiltrada.get(position);
        holder.tvHuesped.setText(b.getHuesped());
        holder.tvHabitacion.setText(b.getHabitacion());
        holder.tvFechas.setText(b.getFechaCheckin() + " → " + b.getFechaCheckout());
        holder.tvEstado.setText(estadoLabel(b.getEstado()));
        holder.tvEstado.setTextColor(ContextCompat.getColor(context, estadoColor(b.getEstado())));
        holder.itemView.setOnClickListener(v -> listener.onBookingClick(b));
        holder.btnDetails.setOnClickListener(v -> listener.onBookingClick(b));
        holder.btnCall.setOnClickListener(v -> listener.onCallClick(b));
    }

    private String estadoLabel(String estado) {
        switch (estado) {
            case "confirmed": return "Confirmada";
            case "pending": return "Pendiente";
            case "cancelled": return "Cancelada";
            case "completed": return "Completada";
            default: return estado;
        }
    }

    private int estadoColor(String estado) {
        switch (estado) {
            case "confirmed": return R.color.hg_green;
            case "pending": return R.color.hg_gold_dark;
            case "cancelled": return R.color.hg_red;
            case "completed": return R.color.hg_gray_nav;
            default: return R.color.hg_gray;
        }
    }

    @Override
    public int getItemCount() { return listaFiltrada.size(); }
}
