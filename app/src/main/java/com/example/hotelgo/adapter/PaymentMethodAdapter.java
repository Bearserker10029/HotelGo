package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.PaymentMethod;

import java.util.List;

public class PaymentMethodAdapter extends RecyclerView.Adapter<PaymentMethodAdapter.PaymentViewHolder> {

    public interface OnDeleteClickListener {
        void onDeleteClick(PaymentMethod method);
    }

    private final List<PaymentMethod> methods;
    private final OnDeleteClickListener deleteListener;
    private int selectedPosition = 0;

    public PaymentMethodAdapter(List<PaymentMethod> methods) {
        this(methods, null);
    }

    public PaymentMethodAdapter(List<PaymentMethod> methods, OnDeleteClickListener deleteListener) {
        this.methods = methods;
        this.deleteListener = deleteListener;
    }

    @NonNull
    @Override
    public PaymentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_payment_method, parent, false);
        return new PaymentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PaymentViewHolder holder, int position) {
        PaymentMethod method = methods.get(position);
        holder.icon.setImageResource(method.getIconRes());
        holder.name.setText(method.getName());
        holder.digits.setText(method.getLastDigits());
        holder.radio.setChecked(position == selectedPosition);

        holder.delete.setVisibility(deleteListener == null ? View.GONE : View.VISIBLE);
        holder.delete.setAlpha(methods.size() > 1 ? 1f : .35f);
        holder.delete.setOnClickListener(v -> {
            if (deleteListener != null) deleteListener.onDeleteClick(method);
        });
        
        holder.itemView.setOnClickListener(v -> {
            int old = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            notifyItemChanged(old);
            notifyItemChanged(selectedPosition);
        });
    }

    @Override
    public int getItemCount() {
        return methods.size();
    }

    static class PaymentViewHolder extends RecyclerView.ViewHolder {
        ImageView icon, delete;
        TextView name, digits;
        RadioButton radio;

        PaymentViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.imgPaymentIcon);
            name = itemView.findViewById(R.id.tvPaymentName);
            digits = itemView.findViewById(R.id.tvPaymentDigits);
            radio = itemView.findViewById(R.id.rbPayment);
            delete = itemView.findViewById(R.id.btnDeletePayment);
        }
    }
}
