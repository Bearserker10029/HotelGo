package com.example.hotelgo.client.fragments;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.hotelgo.R;
import com.example.hotelgo.adapter.ChatAdapter;
import com.example.hotelgo.admin.AdminNotifications;
import com.example.hotelgo.chatbot.HotelBot;
import com.example.hotelgo.data.ProfileRepository;
import com.example.hotelgo.data.ChatRepository;
import com.example.hotelgo.data.QuickRepliesRepository;
import com.example.hotelgo.data.ReservationRepository;
import com.example.hotelgo.firestore.ChatDto;
import com.example.hotelgo.firestore.ChatFirestore;
import com.example.hotelgo.model.ChatMessage;
import com.example.hotelgo.model.Reservation;
import com.google.firebase.firestore.ListenerRegistration;

/**
 * Chat privado cliente ↔ hotel de una reserva. Lo usan ambos roles: el cliente
 * (desde el detalle de su reserva) y el administrador (desde Mensajes o la reserva).
 * <p>
 * Lab 6: la conversación vive en Cloud Firestore (chats/{código}) y se escucha en tiempo real. Mientras la
 * conversación está en modo "bot", el asistente virtual responde lo automatizable; lo interno lo deriva al
 * encargado de oficina, y desde ese momento solo responde una persona hasta que el admin la devuelva al bot.
 */
public class ChatFragment extends Fragment {

    public static final String ARG_RESERVATION_CODE = "reservationCode";
    public static final String ARG_VIEWER = "viewer";
    public static final String ARG_TITLE = "title";
    public static final String ARG_PHONE = "phone";

    /** Pausa antes de que el asistente "escriba": se siente como una conversación y no como un eco. */
    private static final long BOT_DELAY_MS = 700;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private String code;
    private String viewer;
    private boolean isHotel;
    private ChatAdapter adapter;
    private RecyclerView rvMessages;
    private View banner;
    private TextView tvBannerText;
    private TextView tvBannerAction;
    private TextView tvSubtitle;
    private EditText etMessage;
    private View btnSend;

    private ListenerRegistration mensajesListener;
    private ListenerRegistration estadoListener;
    private final Runnable alCambiarDisponibilidad = this::actualizarDisponibilidad;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                              @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.client_chat, container, false);
    }

    /** Cliente: teléfono del hotel de la reserva. Hotel: teléfono del huésped de esa reserva. */
    @Nullable
    private String resolvePhone() {
        if (isHotel) {
            com.example.hotelgo.model.Booking booking = com.example.hotelgo.data.BookingRepository.findByCode(code);
            return booking != null ? booking.getTelefono() : null;
        }
        com.example.hotelgo.model.Reservation reservation = com.example.hotelgo.data.ReservationRepository.findByCode(code);
        if (reservation == null) return null;
        com.example.hotelgo.model.Hotel hotel = com.example.hotelgo.data.HotelRepository.findById(reservation.getHotelId());
        return hotel != null ? hotel.getPhone() : null;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments() != null ? getArguments() : new Bundle();
        code = args.getString(ARG_RESERVATION_CODE, "");
        if (code.isEmpty()) {
            Toast.makeText(requireContext(), "Conversación no disponible", Toast.LENGTH_SHORT).show();
            Navigation.findNavController(view).navigateUp(); return;
        }
        viewer = args.getString(ARG_VIEWER, ChatMessage.FROM_CLIENT);
        isHotel = ChatMessage.FROM_HOTEL.equals(viewer);
        String phone = args.getString(ARG_PHONE, "");

        ((TextView) view.findViewById(R.id.tvChatTitle)).setText(args.getString(ARG_TITLE, "Kuntur Wasi Boutique"));
        tvSubtitle = view.findViewById(R.id.tvChatSubtitle);
        tvSubtitle.setText("Reserva " + code + " • activa");
        ((ImageView) view.findViewById(R.id.imgChatAvatar)).setImageResource(isHotel ? R.drawable.ic_person : R.drawable.ic_hotel);

        banner = view.findViewById(R.id.bannerChat);
        tvBannerText = view.findViewById(R.id.tvBannerText);
        tvBannerAction = view.findViewById(R.id.tvBannerAction);

        view.findViewById(R.id.btnBack).setOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        view.findViewById(R.id.btnCall).setOnClickListener(v -> {
            String numero = phone;
            if (numero == null || numero.trim().isEmpty()) numero = resolvePhone(); // el teléfono real, no uno fijo
            if (numero == null || numero.trim().isEmpty()) {
                Toast.makeText(requireContext(), isHotel
                        ? "Este huésped no registró un teléfono"
                        : "El hotel aún no registró un teléfono", Toast.LENGTH_LONG).show();
                return;
            }
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + numero.trim())));
        });

        // Sin un proveedor de almacenamiento (ver el plan de proyecto) no hay dónde subir un adjunto todavía:
        // se quita el botón en vez de dejar un "Próximamente" en el flujo de entrega.
        view.findViewById(R.id.btnAttach).setVisibility(View.GONE);

        rvMessages = view.findViewById(R.id.rvMessages);
        LinearLayoutManager layoutManager = new LinearLayoutManager(requireContext());
        layoutManager.setStackFromEnd(true);
        rvMessages.setLayoutManager(layoutManager);
        adapter = new ChatAdapter(ChatRepository.getConversation(code), viewer);
        rvMessages.setAdapter(adapter);

        // El admin puede devolver la conversación al asistente cuando ya resolvió el tema
        tvBannerAction.setOnClickListener(v -> {
            ChatFirestore.actualizarEstado(code, ChatDto.ESTADO_BOT, false);
            Toast.makeText(requireContext(), "El asistente virtual vuelve a atender este chat", Toast.LENGTH_SHORT).show();
        });

        // El chat no tiene barra inferior: el cuadro de texto se separa de la barra de gestos
        com.example.hotelgo.util.EdgeToEdgeUtils.applyBottomInset(view.findViewById(R.id.inputBar));
        etMessage = view.findViewById(R.id.etMessage);
        btnSend = view.findViewById(R.id.btnSend);
        if (isHotel) bindQuickReplies(view, etMessage);

        btnSend.setOnClickListener(v -> {
            if (!chatAbierto()) return; // por si el estado cambió mientras el teclado estaba abierto
            String text = etMessage.getText().toString().trim();
            if (TextUtils.isEmpty(text)) {
                return;
            }
            etMessage.setText("");
            send(text);
        });
        actualizarDisponibilidad();
    }

    /**
     * El chat solo está disponible mientras la reserva está confirmada (ni pendiente -el hotel aún no la
     * confirmó-, ni cancelada, ni completada -la estadía ya terminó-). Las reglas de Firestore exigen lo
     * mismo; esto evita además que el huésped o el admin escriban pensando que el mensaje se guardó cuando
     * en realidad Firestore lo habría rechazado.
     */
    private boolean chatAbierto() {
        if (isHotel) {
            com.example.hotelgo.model.Booking b = com.example.hotelgo.data.BookingRepository.findByCode(code);
            return b != null && com.example.hotelgo.data.BookingRepository.CONFIRMED.equals(b.getEstado());
        }
        Reservation r = ReservationRepository.findByCode(code);
        return r != null && Reservation.CONFIRMED.equals(r.getStatus());
    }

    private void actualizarDisponibilidad() {
        if (etMessage == null || btnSend == null || !isAdded()) return;
        boolean abierto = chatAbierto();
        boolean soloLectura = !isHotel && !abierto;
        etMessage.setEnabled(abierto);
        btnSend.setEnabled(abierto);
        etMessage.setHint(abierto ? "Escribe un mensaje…" : "Esta conversación ya no está disponible");

        if (soloLectura) {
            etMessage.setVisibility(View.GONE);
            btnSend.setVisibility(View.GONE);
            if (getView() != null) {
                getView().findViewById(R.id.scrollQuickReplies).setVisibility(View.GONE);
                getView().findViewById(R.id.btnAttach).setVisibility(View.GONE);
            }
            banner.setVisibility(View.VISIBLE);
            tvBannerText.setText("La reserva finalizó. Esta conversación es de solo lectura.");
            tvBannerAction.setVisibility(View.GONE);
        } else {
            etMessage.setVisibility(View.VISIBLE);
            btnSend.setVisibility(View.VISIBLE);
            if (!isHotel && banner != null) banner.setVisibility(View.GONE);
        }
        if (tvSubtitle != null && !abierto) {
            tvSubtitle.setText("Reserva " + code + " • conversación cerrada");
        }
    }

    /**
     * Plantillas del hotel: tocar una la copia en el campo de texto (se puede editar antes de enviar). El chip "+"
     * guarda como plantilla lo escrito, y una pulsación larga quita las propias.
     */
    private void bindQuickReplies(View view, EditText etMessage) {
        View scroll = view.findViewById(R.id.scrollQuickReplies);
        android.widget.LinearLayout row = view.findViewById(R.id.llQuickReplies);
        scroll.setVisibility(View.VISIBLE);
        Context context = requireContext();
        float density = getResources().getDisplayMetrics().density;
        row.removeAllViews();

        for (String template : QuickRepliesRepository.getAll(context)) {
            TextView chip = chip(context, template.length() > 28 ? template.substring(0, 27) + "…" : template, density);
            chip.setOnClickListener(v -> {
                etMessage.setText(template);
                etMessage.setSelection(template.length());
                etMessage.requestFocus();
            });
            if (QuickRepliesRepository.getCustom(context).contains(template)) {
                chip.setOnLongClickListener(v -> {
                    new androidx.appcompat.app.AlertDialog.Builder(context)
                            .setTitle("Quitar plantilla")
                            .setMessage(template)
                            .setNegativeButton("Cancelar", null)
                            .setPositiveButton("Quitar", (d, w) -> {
                                QuickRepliesRepository.remove(context, template);
                                bindQuickReplies(view, etMessage);
                            }).show();
                    return true;
                });
            }
            row.addView(chip);
        }

        TextView add = chip(context, "+ Guardar como plantilla", density);
        add.setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();
            if (text.length() < 5) {
                Toast.makeText(context, "Escribe primero el mensaje que quieres guardar", Toast.LENGTH_SHORT).show();
                return;
            }
            QuickRepliesRepository.add(context, text);
            Toast.makeText(context, "Plantilla guardada", Toast.LENGTH_SHORT).show();
            bindQuickReplies(view, etMessage);
        });
        row.addView(add);
    }

    private static TextView chip(Context context, String text, float density) {
        TextView chip = new TextView(context);
        chip.setText(text);
        chip.setTextSize(12);
        chip.setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.hg_gold_dark));
        chip.setBackgroundResource(R.drawable.bg_chip_cream);
        int h = Math.round(12 * density);
        int v = Math.round(7 * density);
        chip.setPadding(h, v, h, v);
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = Math.round(8 * density);
        chip.setLayoutParams(lp);
        return chip;
    }

    @Override
    public void onStart() {
        super.onStart();
        if (isHotel) {
            com.example.hotelgo.data.BookingRepository.addListener(alCambiarDisponibilidad);
        } else {
            ReservationRepository.addListener(alCambiarDisponibilidad);
        }
        // Los listeners viven solo mientras el chat está a la vista (se quitan en onStop)
        mensajesListener = ChatFirestore.escucharMensajes(code, mensaje -> {
            if (adapter != null && ChatRepository.receive(code, mensaje)) {
                int position = adapter.insertMessage(mensaje);
                rvMessages.scrollToPosition(position);
            }
        });
        estadoListener = ChatFirestore.escucharEstado(code, (id, chat) -> {
            ChatRepository.setEstado(code, chat);
            showStatus(chat);
        });
    }

    @Override
    public void onStop() {
        super.onStop();
        if (mensajesListener != null) mensajesListener.remove();
        if (estadoListener != null) estadoListener.remove();
        mensajesListener = null;
        estadoListener = null;
        if (isHotel) {
            com.example.hotelgo.data.BookingRepository.removeListener(alCambiarDisponibilidad);
        } else {
            ReservationRepository.removeListener(alCambiarDisponibilidad);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        adapter = null;
        rvMessages = null;
        banner = null;
        tvBannerText = null;
        tvBannerAction = null;
        tvSubtitle = null;
        etMessage = null;
        btnSend = null;
    }

    /** Quién atiende ahora: lo muestra el subtítulo y el aviso bajo la barra superior. */
    private void showStatus(ChatDto chat) {
        if (banner == null) return;
        if (!isHotel && !chatAbierto()) {
            banner.setVisibility(View.VISIBLE);
            tvBannerText.setText("La reserva finalizó. Esta conversación es de solo lectura.");
            tvBannerAction.setVisibility(View.GONE);
            tvSubtitle.setText("Reserva " + code + " • conversación cerrada");
            return;
        }
        boolean humano = ChatDto.ESTADO_HUMANO.equals(chat.getEstado());
        if (isHotel) {
            banner.setVisibility(humano ? View.VISIBLE : View.GONE);
            tvBannerText.setText(chat.isRequiereAtencion()
                    ? "El asistente derivó esta consulta: responde para atenderla."
                    : "Atiendes tú. El asistente virtual está en pausa.");
            tvBannerAction.setVisibility(humano ? View.VISIBLE : View.GONE);
        } else {
            banner.setVisibility(humano ? View.VISIBLE : View.GONE);
            tvBannerText.setText(chat.isRequiereAtencion()
                    ? "Avisé al encargado de recepción. Te responderá por aquí en breve."
                    : "Te atiende el encargado de recepción.");
            tvBannerAction.setVisibility(View.GONE);
            tvSubtitle.setText(humano ? "Reserva " + code + " • Atiende recepción"
                    : "Reserva " + code + " • Asistente virtual");
        }
    }

    private void send(String text) {
        Context appContext = requireContext().getApplicationContext();
        String guest = ProfileRepository.fullName(appContext, ProfileRepository.ROLE_CLIENT);

        // Se guarda en la conversación (memoria + Firestore) con fecha y hora
        ChatMessage sent = ChatRepository.send(code, viewer, text, isHotel ? null : guest);
        adapter.addMessage(sent);
        rvMessages.scrollToPosition(adapter.getItemCount() - 1);

        if (isHotel) {
            // Cuando una persona del hotel escribe, atiende ella: el asistente se pausa y ya no hay nada pendiente
            ChatFirestore.actualizarEstado(code, ChatDto.ESTADO_HUMANO, false);
            return;
        }

        if (ChatRepository.atiendeHumano(code)) {
            // El encargado ya está en la conversación: el bot no interviene, solo se le avisa
            AdminNotifications.notifyNewChatMessage(appContext, guest, code);
            return;
        }

        // Atiende el asistente virtual: responde él o deriva al encargado
        Reservation reservation = ReservationRepository.findByCode(code);
        HotelBot.Respuesta reply = HotelBot.responder(text, reservation, guest);
        handler.postDelayed(() -> botReply(appContext, guest, reply), BOT_DELAY_MS);
    }

    private void botReply(Context appContext, String guest, HotelBot.Respuesta reply) {
        ChatMessage message = ChatRepository.send(code, ChatMessage.FROM_BOT, reply.texto, null);
        // Si el huésped salió del chat mientras "escribía", el mensaje queda guardado igual
        if (adapter != null && rvMessages != null) {
            adapter.addMessage(message);
            rvMessages.scrollToPosition(adapter.getItemCount() - 1);
        }
        if (reply.derivar) {
            // A partir de aquí atiende una persona; el admin recibe la alerta con el motivo
            ChatFirestore.actualizarEstado(code, ChatDto.ESTADO_HUMANO, true);
            AdminNotifications.notifyChatEscalated(appContext, guest, code, reply.motivo);
        }
    }
}
