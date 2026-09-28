package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.ExtraCharge;

import java.util.List;
import java.util.Locale;

public class ExtraChargeAdapter extends RecyclerView.Adapter<ExtraChargeAdapter.ChargeViewHolder> {

    public interface OnDeleteListener {
        void onDelete(ExtraCharge charge);
    }

    private final List<ExtraCharge> charges;
    @Nullable
    private final OnDeleteListener onDelete;

    /** @param onDelete null cuando el cobro ya se realizó y los cargos no se pueden modificar. */
    public ExtraChargeAdapter(List<ExtraCharge> charges, @Nullable OnDeleteListener onDelete) {
        this.charges = charges;
        this.onDelete = onDelete;
    }

    @NonNull
    @Override
    public ChargeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_extra_charge, parent, false);
        return new ChargeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChargeViewHolder holder, int position) {
        ExtraCharge charge = charges.get(position);
        holder.reason.setText(charge.getReason());
        holder.amount.setText(String.format(Locale.US, "S/ %,.2f", charge.getAmount()));
        holder.observation.setText(charge.getObservation());
        holder.delete.setVisibility(onDelete == null ? View.GONE : View.VISIBLE);
        if (onDelete != null) holder.delete.setOnClickListener(v -> onDelete.onDelete(charge));
    }

    @Override
    public int getItemCount() {
        return charges.size();
    }

    static class ChargeViewHolder extends RecyclerView.ViewHolder {
        TextView reason, amount, observation;
        View delete;

        ChargeViewHolder(@NonNull View itemView) {
            super(itemView);
            reason = itemView.findViewById(R.id.tvChargeReason);
            amount = itemView.findViewById(R.id.tvChargeAmount);
            observation = itemView.findViewById(R.id.tvChargeObservation);
            delete = itemView.findViewById(R.id.btnDeleteCharge);
        }
    }
}
