package com.example.hotelgo.common;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.example.hotelgo.R;

/** Contenido institucional compartido por los cuatro roles. */
public class SupportInfoFragment extends Fragment {
    public static final String ARG_SECTION = "section";
    public static final String TERMS = "terms";
    public static final String HELP = "help";
    public static final String ABOUT = "about";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.common_support_info, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String section = getArguments() != null ? getArguments().getString(ARG_SECTION, HELP) : HELP;
        String title;
        String body;
        switch (section) {
            case TERMS:
                title = "Términos y condiciones";
                body = "Al usar HotelGo aceptas que las reservas, pagos simulados y servicios adicionales se gestionan según la información publicada por cada hotel.\n\n"
                        + "Las fechas, el número de huéspedes y la capacidad de la habitación deben ser correctos. No se permiten reservas superpuestas para una misma cuenta.\n\n"
                        + "Los servicios gratuitos o con costo se informan antes de confirmar. El servicio de taxi está sujeto a disponibilidad y a las condiciones del hotel; el código QR es personal y sirve para validar la finalización del viaje.\n\n"
                        + "Puedes cancelar o gestionar tus datos desde la aplicación. El uso indebido, la suplantación o el acceso a información de otros usuarios no están permitidos.";
                break;
            case ABOUT:
                title = "Acerca de HotelGo";
                body = "HotelGo es una aplicación para gestionar reservas de alojamiento, servicios del hotel y traslados al aeropuerto.\n\n"
                        + "Versión 1.0.0\nAplicación nativa para Android 14 o posterior.\n\n"
                        + "Proyecto académico desarrollado para la Pontificia Universidad Católica del Perú. Tus datos se utilizan únicamente para operar tu cuenta, tus reservas y los servicios que solicites.";
                break;
            default:
                title = "Ayuda y soporte";
                body = "¿Necesitas ayuda con una reserva, un pago o un viaje?\n\n"
                        + "• Revisa primero que tus fechas, huéspedes y método de pago sean válidos.\n"
                        + "• En una reserva activa puedes comunicarte con el hotel desde el chat.\n"
                        + "• Si el taxi no está disponible, tus demás reservas no se ven afectadas.\n"
                        + "• Para finalizar un traslado, muestra al taxista el QR asociado a tu servicio.\n\n"
                        + "Si el problema continúa, escríbenos y comparte el código de tu reserva o viaje.";
        }
        ((TextView) view.findViewById(R.id.tvInfoTitle)).setText(title);
        ((TextView) view.findViewById(R.id.tvInfoBody)).setText(body);
        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        View contact = view.findViewById(R.id.btnContactSupport);
        contact.setVisibility(HELP.equals(section) ? View.VISIBLE : View.GONE);
        contact.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:soporte@hotelgo.pe"));
            intent.putExtra(Intent.EXTRA_SUBJECT, "Solicitud de soporte HotelGo");
            startActivity(intent);
        });
    }
}
