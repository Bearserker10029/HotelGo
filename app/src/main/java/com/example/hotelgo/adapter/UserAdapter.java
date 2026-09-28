package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.User;

import java.util.List;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {

    public interface OnUserClickListener {
        void onUserClick(User user);
    }

    private final List<User> lista;
    private final Context context;
    private final OnUserClickListener listener;

    public UserAdapter(List<User> lista, Context context, OnUserClickListener listener) {
        this.lista = lista;
        this.context = context;
        this.listener = listener;
    }

    public class UserViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvEmail, tvRol, tvEstado;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvUserNombre);
            tvEmail = itemView.findViewById(R.id.tvUserEmail);
            tvRol = itemView.findViewById(R.id.tvUserRol);
            tvEstado = itemView.findViewById(R.id.tvUserEstado);
        }
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        User user = lista.get(position);
        holder.tvNombre.setText(user.getNombre());
        holder.tvEmail.setText(user.getEmail());
        holder.tvRol.setText(user.getRol());

        // Lógica dinámica para el estado y el color
        if (user.isActivo()) {
            holder.tvEstado.setText("Activo");
            holder.tvEstado.setTextColor(context.getColor(R.color.hg_green));
        } else {
            holder.tvEstado.setText("Suspendido");
            holder.tvEstado.setTextColor(context.getColor(R.color.hg_red));
        }

        holder.itemView.setOnClickListener(v -> listener.onUserClick(user));
    }

    @Override
    public int getItemCount() { return lista.size(); }
}
