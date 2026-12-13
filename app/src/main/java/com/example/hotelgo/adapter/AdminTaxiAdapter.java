package com.example.hotelgo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.TaxiService;

import java.util.List;
import java.util.Locale;

/**
 * Estado de los taxis de los huéspedes, en los términos que pide el admin:
 * taxista asignado, en camino a recoger y llegó al destino.
 */
public class AdminTaxiAdapter extends RecyclerView.Adapter<AdminTaxiAdapter.TaxiViewHolder> {

    private final List<TaxiService> services;

    public AdminTaxiAdapter(List<TaxiService> services) {
        this.services = services;
    }

    @NonNull
    @Override
    public TaxiViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_taxi, parent, false);
        return new TaxiViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaxiViewHolder holder, int position) {
        TaxiService service = services.get(position);
        Context context = holder.itemView.getContext();

        holder.guest.setText(service.getGuestName());
        holder.route.setText(service.originName() + " → " + service.destinationName() + "\n" + service.directionLabel()
                + " • " + service.partyLabel() + " • Lo paga el hotel");

        String label;
        int badge;
        int color;
        switch (service.getStatus()) {
            case TaxiService.ASIGNADO:
                label = "Taxista asignado";
                badge = R.drawable.bg_badge_blue;
                color = R.color.hg_blue;
                break;
            case TaxiService.EN_CAMINO:
                label = "En camino a recoger";
                badge = R.drawable.bg_badge_gold;
                color = R.color.hg_gold_dark;
                break;
            case TaxiService.EN_TRASLADO:
                label = "En traslado";
                badge = R.drawable.bg_badge_gold;
                color = R.color.hg_gold_dark;
                break;
            case TaxiService.FINALIZADO:
                label = "Llegó al destino";
                badge = R.drawable.bg_badge_green;
                color = R.color.hg_green;
                break;
            default:
                label = "Sin taxista";
                badge = R.drawable.bg_badge_red;
                color = R.color.hg_red;
                break;
        }
        holder.status.setText(label);
        holder.status.setBackgroundResource(badge);
        holder.status.setTextColor(ContextCompat.getColor(context, color));

        boolean hasDriver = service.hasDriver();
        holder.driverRow.setVisibility(hasDriver ? View.VISIBLE : View.GONE);
        holder.waiting.setVisibility(hasDriver ? View.GONE : View.VISIBLE);
        if (!hasDriver) return;

        holder.driver.setText(String.format(Locale.US, "%s • ★ %.1f", service.getDriverName(), service.getDriverRating()));
        holder.vehicle.setText(service.getVehicle() + " • " + service.getPlate());

        boolean hasPhoto = service.getDriverPhotoRes() != 0;
        holder.photo.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
        if (hasPhoto) holder.photo.setImageResource(service.getDriverPhotoRes());
        String[] parts = service.getDriverName().split(" ");
        holder.initials.setText((parts[0].substring(0, 1) + (parts.length > 1 ? parts[1].substring(0, 1) : "")).toUpperCase());

        boolean moving = TaxiService.ASIGNADO.equals(service.getStatus()) || TaxiService.EN_CAMINO.equals(service.getStatus());
        holder.eta.setVisibility(moving ? View.VISIBLE : View.GONE);
        holder.eta.setText(service.getEtaMinutes() + " min");
    }

    @Override
    public int getItemCount() {
        return services.size();
    }

    static class TaxiViewHolder extends RecyclerView.ViewHolder {
        TextView guest, route, status, initials, driver, vehicle, eta, waiting;
        ImageView photo;
        View driverRow;

        TaxiViewHolder(@NonNull View itemView) {
            super(itemView);
            guest = itemView.findViewById(R.id.tvTaxiGuest);
            route = itemView.findViewById(R.id.tvTaxiRoute);
            status = itemView.findViewById(R.id.tvTaxiStatus);
            initials = itemView.findViewById(R.id.tvDriverInitials);
            photo = itemView.findViewById(R.id.imgDriverPhoto);
            driver = itemView.findViewById(R.id.tvTaxiDriver);
            vehicle = itemView.findViewById(R.id.tvTaxiVehicle);
            eta = itemView.findViewById(R.id.tvTaxiEta);
            waiting = itemView.findViewById(R.id.tvTaxiWaiting);
            driverRow = itemView.findViewById(R.id.layoutTaxiDriver);
        }
    }
}
