package com.example.hotelgo.admin.fragments;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;
import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.BookingRepository;
import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Booking;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.Room;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Calendario de ocupación: vista mensual con las habitaciones libres de cada día. Cuentan como ocupadas las
 * reservas confirmadas y las pendientes (las dos retienen la habitación); las canceladas y completadas no.
 * Al tocar un día se ve cuarto por cuarto quién lo ocupa.
 */
public class AdminCalendarFragment extends Fragment {

    private final Runnable refresh = this::render;
    private Hotel hotel;
    private YearMonth month = YearMonth.now();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        return inflater.inflate(R.layout.admin_calendar, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        super.onViewCreated(view, state);
        hotel = AdminHotelRepository.getHotel();
        if (hotel == null) {
            Toast.makeText(requireContext(), "Aún no tienes un hotel asignado", Toast.LENGTH_LONG).show();
            Navigation.findNavController(view).navigateUp();
            return;
        }
        ((TextView) view.findViewById(R.id.tvCalendarHotel)).setText(hotel.getName());
        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        view.findViewById(R.id.btnPrevMonth).setOnClickListener(v -> {
            month = month.minusMonths(1);
            render();
        });
        view.findViewById(R.id.btnNextMonth).setOnClickListener(v -> {
            month = month.plusMonths(1);
            render();
        });
        drawWeekdays(view);
        render();
    }

    @Override
    public void onStart() {
        super.onStart();
        BookingRepository.addListener(refresh);
        RoomRepository.addListener(refresh);
    }

    @Override
    public void onStop() {
        BookingRepository.removeListener(refresh);
        RoomRepository.removeListener(refresh);
        super.onStop();
    }

    private void drawWeekdays(View view) {
        GridLayout grid = view.findViewById(R.id.gridWeekdays);
        grid.removeAllViews();
        for (int i = 1; i <= 7; i++) {
            TextView label = new TextView(requireContext());
            label.setText(java.time.DayOfWeek.of(i).getDisplayName(TextStyle.NARROW, new Locale("es", "PE")));
            label.setGravity(Gravity.CENTER);
            label.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_gray));
            label.setTextSize(12);
            label.setTypeface(null, android.graphics.Typeface.BOLD);
            grid.addView(label, cellParams(i - 1, 0, 28));
        }
    }

    private GridLayout.LayoutParams cellParams(int column, int row, int heightDp) {
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams(GridLayout.spec(row), GridLayout.spec(column, 1f));
        lp.width = 0;
        lp.height = Math.round(heightDp * getResources().getDisplayMetrics().density);
        int m = Math.round(2 * getResources().getDisplayMetrics().density);
        lp.setMargins(m, m, m, m);
        return lp;
    }

    private void render() {
        View view = getView();
        if (view == null || !isAdded() || hotel == null) return;
        ((TextView) view.findViewById(R.id.tvCalendarMonth)).setText(capitalize(
                month.getMonth().getDisplayName(TextStyle.FULL, new Locale("es", "PE"))) + " " + month.getYear());

        List<Room> rooms = bookableRooms();
        int total = rooms.size();
        List<Booking> active = activeBookings();

        GridLayout grid = view.findViewById(R.id.gridDays);
        grid.removeAllViews();
        int firstColumn = month.atDay(1).getDayOfWeek().getValue() - 1; // lunes = 0
        int days = month.lengthOfMonth();
        long occupiedDays = 0;
        int fullDays = 0;
        for (int day = 1; day <= days; day++) {
            LocalDate date = month.atDay(day);
            int occupied = countOccupied(active, rooms, date);
            int free = Math.max(0, total - occupied);
            occupiedDays += occupied;
            if (total > 0 && free == 0) fullDays++;
            int position = firstColumn + day - 1;
            grid.addView(dayCell(date, free, total), cellParams(position % 7, position / 7, 52));
        }

        double pct = total == 0 ? 0 : occupiedDays * 100.0 / ((double) total * days);
        ((TextView) view.findViewById(R.id.tvCalendarSummary)).setText(total == 0
                ? "Registra habitaciones para ver la ocupación."
                : String.format(Locale.US, "%d habitaciones • Ocupación del mes: %.0f%% • Días llenos: %d", total,
                pct, fullDays));
    }

    private TextView dayCell(LocalDate date, int free, int total) {
        TextView cell = new TextView(requireContext());
        cell.setText(date.getDayOfMonth() + "\n" + (total == 0 ? "–" : free + "/" + total));
        cell.setGravity(Gravity.CENTER);
        cell.setTextSize(11);
        cell.setTextColor(ContextCompat.getColor(requireContext(), R.color.hg_ink));
        int base;
        if (total == 0) {
            base = ContextCompat.getColor(requireContext(), R.color.hg_gray);
        } else {
            double occupancy = 1.0 - (double) free / total;
            base = ContextCompat.getColor(requireContext(),
                    occupancy >= 0.85 ? R.color.hg_red : occupancy >= 0.4 ? R.color.hg_gold : R.color.hg_green);
        }
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(12f);
        bg.setColor(Color.argb(60, Color.red(base), Color.green(base), Color.blue(base)));
        if (date.equals(LocalDate.now())) bg.setStroke(4, ContextCompat.getColor(requireContext(), R.color.hg_gold_dark));
        cell.setBackground(bg);
        cell.setOnClickListener(v -> showDay(date));
        return cell;
    }

    /** Habitaciones que se pueden reservar (las que están en mantenimiento no cuentan como libres). */
    private List<Room> bookableRooms() {
        List<Room> list = new ArrayList<>();
        for (Room room : RoomRepository.getAdminRooms()) {
            if (!"maintenance".equals(room.getEstado())) list.add(room);
        }
        return list;
    }

    private static List<Booking> activeBookings() {
        List<Booking> list = new ArrayList<>();
        for (Booking b : BookingRepository.getAll()) {
            if (BookingRepository.CONFIRMED.equals(b.getEstado()) || BookingRepository.PENDING.equals(b.getEstado())) {
                list.add(b);
            }
        }
        return list;
    }

    private static int countOccupied(List<Booking> bookings, List<Room> rooms, LocalDate date) {
        int count = 0;
        for (Room room : rooms) if (occupant(bookings, room, date) != null) count++;
        return count;
    }

    /** La reserva que ocupa esa habitación esa noche (check-in incluido, check-out excluido), o null. */
    @Nullable
    private static Booking occupant(List<Booking> bookings, Room room, LocalDate date) {
        for (Booking b : bookings) {
            if (!b.getRoomIds().contains(room.getId())) continue; // una reserva puede tener varias habitaciones
            try {
                LocalDate in = LocalDate.parse(b.getFechaCheckinIso());
                LocalDate out = LocalDate.parse(b.getFechaCheckoutIso());
                if (!date.isBefore(in) && date.isBefore(out)) return b;
            } catch (DateTimeParseException | NullPointerException ignored) {
                // una reserva con fechas inválidas no ocupa nada
            }
        }
        return null;
    }

    private void showDay(LocalDate date) {
        List<Booking> active = activeBookings();
        StringBuilder text = new StringBuilder();
        for (Room room : RoomRepository.getAdminRooms()) {
            text.append(room.getNumero()).append(" · ").append(room.getTipo()).append("\n   ");
            if ("maintenance".equals(room.getEstado())) {
                text.append("En mantenimiento");
            } else {
                Booking b = occupant(active, room, date);
                text.append(b == null ? "Libre" : "Ocupada: " + b.getHuesped() + " (" + b.getCodigo() + ")"
                        + (BookingRepository.PENDING.equals(b.getEstado()) ? " • por confirmar" : ""));
            }
            text.append("\n\n");
        }
        if (text.length() == 0) text.append("Este hotel aún no tiene habitaciones registradas.");
        new AlertDialog.Builder(requireContext())
                .setTitle(com.example.hotelgo.model.Reservation.formatLong(date))
                .setMessage(text.toString().trim())
                .setPositiveButton("Cerrar", null)
                .show();
    }

    private static String capitalize(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
