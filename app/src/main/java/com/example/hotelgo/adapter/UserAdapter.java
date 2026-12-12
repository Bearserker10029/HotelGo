package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.storage.FotoStorage;
import java.io.File;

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
        ImageView imgAvatar;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvUserNombre);
            tvEmail = itemView.findViewById(R.id.tvUserEmail);
            tvRol = itemView.findViewById(R.id.tvUserRol);
            tvEstado = itemView.findViewById(R.id.tvUserEstado);
            imgAvatar = itemView.findViewById(R.id.imgUserAvatar);
            ((FrameLayout) imgAvatar.getParent()).setClipToOutline(true);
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

        mostrarFoto(holder, user);

        holder.itemView.setOnClickListener(v -> listener.onUserClick(user));
    }

    /** Foto de perfil real (S3, por uid y rol). Sin foto o sin uid se conserva el ícono por defecto. */
    private void mostrarFoto(UserViewHolder holder, User user) {
        ImageView img = holder.imgAvatar;
        // el ViewHolder se recicla: se restaura el ícono antes de decidir
        ViewGroup.LayoutParams lp = img.getLayoutParams();
        float d = context.getResources().getDisplayMetrics().density;
        lp.width = lp.height = (int) (22 * d);
        img.setLayoutParams(lp);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        img.setImageResource(R.drawable.ic_person);
        img.setImageTintList(android.content.res.ColorStateList.valueOf(context.getColor(R.color.hg_gold_dark)));

        String uid = user.getUid();
        String rol = claveRol(user);
        if (uid == null || uid.isEmpty() || rol == null) return;
        File dir = new File(context.getCacheDir(), "avatars_usuarios");
        if (!dir.exists()) dir.mkdirs();
        File file = new File(dir, uid + "_" + rol + ".jpg");
        if (file.exists()) {
            pintar(img, file);
        } else if (intentadas.add(file.getName())) {
            FotoStorage.descargarPerfilDe(uid, rol, file, hayFoto -> {
                // El fragmento puede haber reemplazado este adaptador por otro mientras bajaba: se avisa a quien esté activo
                if (hayFoto && alBajarFoto != null) alBajarFoto.run();
            });
        }
    }

    private Runnable alBajarFoto;

    /** Quien muestre la lista decide qué repintar cuando termina de bajar una foto (el adaptador puede ya no ser el activo). */
    public void setAlBajarFoto(Runnable alBajarFoto) { this.alBajarFoto = alBajarFoto; }

    private static final java.util.Set<String> intentadas = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static String claveRol(User user) {
        if (User.ROL_CLIENTE.equals(user.getRol())) return ProfileRepository.ROLE_CLIENT;
        if (User.ROL_ADMIN.equals(user.getRol())) return ProfileRepository.ROLE_ADMIN;
        if (User.ROL_TAXISTA.equals(user.getRol())) return ProfileRepository.ROLE_DRIVER;
        return null;
    }

    private static void pintar(ImageView img, File file) {
        Bitmap bitmap = BitmapFactory.decodeFile(file.getPath());
        if (bitmap == null) return;
        ViewGroup.LayoutParams lp = img.getLayoutParams();
        lp.width = lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
        img.setLayoutParams(lp);
        img.setImageTintList(null);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        img.setImageBitmap(bitmap);
    }

    @Override
    public int getItemCount() { return lista.size(); }
}
