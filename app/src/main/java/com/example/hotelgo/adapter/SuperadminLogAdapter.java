package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.SuperadminLog;

import java.util.List;

public class SuperadminLogAdapter extends RecyclerView.Adapter<SuperadminLogAdapter.LogViewHolder> {

    public interface OnLogClickListener {
        void onLogClick(SuperadminLog log);
    }

    private List<SuperadminLog> lista;
    private final Context context;
    private final OnLogClickListener listener;

    public SuperadminLogAdapter(List<SuperadminLog> lista, Context context, OnLogClickListener listener) {
        this.lista = lista;
        this.context = context;
        this.listener = listener;
    }

    public class LogViewHolder extends RecyclerView.ViewHolder {
        TextView tvUser, tvTime, tvAction;
        View viewDot;

        public LogViewHolder(@NonNull View itemView) {
            super(itemView);
            tvUser = itemView.findViewById(R.id.tvLogUser);
            tvTime = itemView.findViewById(R.id.tvLogTime);
            tvAction = itemView.findViewById(R.id.tvLogAction);
            viewDot = itemView.findViewById(R.id.viewLogDot);
        }
    }

    @NonNull
    @Override
    public LogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_superadmin_log, parent, false);
        return new LogViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LogViewHolder holder, int position) {
        SuperadminLog log = lista.get(position);
        holder.tvUser.setText(log.getUserName() + " · " + log.getRoleLabel());
        holder.tvTime.setText(log.getTime());
        holder.tvAction.setText(log.getAction());

        // Lógica para asignar el color del círculo
        int dotResId;
        switch (log.getType()) {
            case SuperadminLog.TYPE_SUCCESS: dotResId = R.drawable.bg_dot_green; break;
            case SuperadminLog.TYPE_WARNING: dotResId = R.drawable.bg_dot_gold; break;
            case SuperadminLog.TYPE_ERROR:   dotResId = R.drawable.bg_dot_solid_red; break;
            case SuperadminLog.TYPE_SYSTEM:  dotResId = R.drawable.bg_dot_blue; break;
            default:                         dotResId = R.drawable.bg_dot_gray; break;
        }
        holder.viewDot.setBackgroundResource(dotResId);

        // Click event
        holder.itemView.setOnClickListener(v -> listener.onLogClick(log));
    }

    /** Cambia la lista mostrada reutilizando el adaptador y animando solo lo que cambió. */
    public void actualizar(List<SuperadminLog> nueva) {
        final List<SuperadminLog> vieja = lista;
        androidx.recyclerview.widget.DiffUtil.DiffResult dif = androidx.recyclerview.widget.DiffUtil.calculateDiff(
                new androidx.recyclerview.widget.DiffUtil.Callback() {
                    @Override public int getOldListSize() { return vieja.size(); }
                    @Override public int getNewListSize() { return nueva.size(); }
                    @Override public boolean areItemsTheSame(int o, int n) {
                        return vieja.get(o).getId() == nueva.get(n).getId();
                    }
                    @Override public boolean areContentsTheSame(int o, int n) {
                        SuperadminLog a = vieja.get(o), b = nueva.get(n);
                        return a.getAction().equals(b.getAction()) && a.getTime().equals(b.getTime())
                                && a.getUserName().equals(b.getUserName());
                    }
                });
        lista = nueva;
        dif.dispatchUpdatesTo(this);
    }

    @Override
    public int getItemCount() { return lista.size(); }
}