package com.example.hotelgo.common;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.text.HtmlCompat;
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
                body =
                        "<b>1. Aceptación</b><br>Al crear una cuenta o usar HotelGo aceptas estos términos.<br><br>" +
                        "<b>2. Tu cuenta</b><br>Eres responsable de la veracidad de tus datos y de mantener en reserva tu contraseña. No está permitido suplantar a otra persona ni acceder a información ajena.<br><br>" +
                        "<b>3. Reservas</b><br>Las fechas, huéspedes y capacidad de la habitación deben ser correctos. Una reserva queda pendiente hasta que el hotel la confirma. No se permiten reservas superpuestas en una misma cuenta.<br><br>" +
                        "<b>4. Cancelaciones</b><br>• Reserva pendiente: reembolso del 100%.<br>• 2 días o más antes del check-in: 100%.<br>• El día anterior: 50%.<br>• El mismo día o después: sin reembolso.<br><br>" +
                        "<b>5. Pagos</b><br>En esta versión, los cobros y reembolsos se registran en la aplicación y no mueven dinero real.<br><br>" +
                        "<b>6. Servicios y traslados</b><br>Los servicios con costo se informan antes de confirmarlos. El taxi está sujeto a disponibilidad y a las condiciones de cada hotel. El código QR del viaje es personal.<br><br>" +
                        "<b>7. Asistente virtual</b><br>Las respuestas del asistente son orientativas y pueden contener errores. Confirma precios, horarios y disponibilidad en la ficha del hotel o por el chat.<br><br>" +
                        "<b>8. Privacidad</b><br>Usamos tus datos para operar tu cuenta, tus reservas y los servicios que solicites. Para ello intervienen proveedores tecnológicos de almacenamiento e inteligencia artificial. No escribas datos sensibles en los chats.<br><br>" +
                        "<i>Última actualización: diciembre de 2026.</i>";
                break;
            case ABOUT:
                title = "Acerca de HotelGo";
                body =
                        "HotelGo reúne en una sola aplicación la reserva de tu alojamiento, los servicios del hotel y tu traslado al aeropuerto.<br><br>" +
                        "<b>Qué puedes hacer</b><br>• Buscar hoteles y reservar habitaciones.<br>• Conversar con el hotel y con el asistente virtual.<br>• Solicitar taxi al aeropuerto y seguir el viaje.<br>• Hacer el check-out y calificar tu estadía.<br><br>" +
                        "<b>Para hoteles y conductores</b><br>Los hoteles administran habitaciones, reservas y servicios. Los conductores reciben y completan traslados.<br><br>" +
                        "Versión 1.0 · Android 14 o posterior<br>© 2026 HotelGo";
                break;
            default:
                title = "Ayuda y soporte";
                body =
                        "¿Necesitas ayuda con una reserva, un pago o un viaje?<br><br>" +
                        "<b>Reservas</b><br>Revisa que las fechas y el número de huéspedes sean válidos. Puedes ver el estado y cancelar desde el detalle de tu reserva.<br><br>" +
                        "<b>Hablar con el hotel</b><br>El chat se habilita cuando el hotel confirma tu reserva y se cierra al hacer el check-out.<br><br>" +
                        "<b>Taxi</b><br>Para finalizar un traslado, muestra al conductor el código QR de tu servicio.<br><br>" +
                        "<b>Notificaciones</b><br>Si no te llegan avisos, activa el permiso en los ajustes del celular.<br><br>" +
                        "¿Sigue el problema? Escríbenos a <b>usuario11@example.com</b> e incluye el código de tu reserva o viaje.";
        }
        ((TextView) view.findViewById(R.id.tvInfoTitle)).setText(title);
        ((TextView) view.findViewById(R.id.tvInfoBody)).setText(HtmlCompat.fromHtml(body, HtmlCompat.FROM_HTML_MODE_LEGACY));
        view.findViewById(R.id.btnBack).setOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        View contact = view.findViewById(R.id.btnContactSupport);
        contact.setVisibility(HELP.equals(section) ? View.VISIBLE : View.GONE);
        contact.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:usuario11@example.com"));
            intent.putExtra(Intent.EXTRA_SUBJECT, "Solicitud de soporte HotelGo");
            try {
                startActivity(intent);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(requireContext(), "Escríbenos a usuario11@example.com", Toast.LENGTH_LONG).show();
            }
        });
    }
}
