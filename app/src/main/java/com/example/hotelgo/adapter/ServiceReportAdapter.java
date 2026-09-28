package com.example.hotelgo.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.model.HotelService;

import java.util.List;
import java.util.Locale;

/** Filas del reporte de ingresos por servicio; la barra es relativa al servicio que más generó. */
public class ServiceReportAdapter extends RecyclerView.Adapter<ServiceReportAdapter.ReportViewHolder> {

    private final List<HotelService> services;
    private final double maxRevenue;

    public ServiceReportAdapter(List<HotelService> services) {
        this.services = services;
        double max = 0;
        for (HotelService s : services) max = Math.max(max, s.getRevenue());
        this.maxRevenue = max;
    }

    @NonNull
    @Override
    public ReportViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_service_report, parent, false);
        return new ReportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReportViewHolder holder, int position) {
        HotelService service = services.get(position);
        holder.rank.setText(String.valueOf(position + 1));
        holder.name.setText(service.getName());
        holder.detail.setText(String.format(Locale.US, "%d %s × S/ %,.2f", service.getTimesUsed(),
                service.getTimesUsed() == 1 ? "uso" : "usos", service.getPrice()));
        holder.revenue.setText(String.format(Locale.US, "S/ %,.2f", service.getRevenue()));
        holder.progress.setProgress(maxRevenue > 0 ? (int) Math.round(service.getRevenue() * 100 / maxRevenue) : 0);
    }

    @Override
    public int getItemCount() {
        return services.size();
    }

    static class ReportViewHolder extends RecyclerView.ViewHolder {
        TextView rank, name, detail, revenue;
        ProgressBar progress;

        ReportViewHolder(@NonNull View itemView) {
            super(itemView);
            rank = itemView.findViewById(R.id.tvReportRank);
            name = itemView.findViewById(R.id.tvReportName);
            detail = itemView.findViewById(R.id.tvReportDetail);
            revenue = itemView.findViewById(R.id.tvReportRevenue);
            progress = itemView.findViewById(R.id.progressReport);
        }
    }
}
