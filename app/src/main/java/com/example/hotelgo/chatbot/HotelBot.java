package com.example.hotelgo.chatbot;

import com.example.hotelgo.data.AdminHotelRepository;
import com.example.hotelgo.data.HotelRepository;
import com.example.hotelgo.model.Hotel;
import com.example.hotelgo.model.HotelService;
import com.example.hotelgo.model.NearbyPlace;
import com.example.hotelgo.model.Reservation;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * Asistente virtual del hotel, nivel 1: reglas por intención (sin internet, sin costo).
 * <p>
 * Responde lo que se puede automatizar con datos reales de la app (horarios, servicios, ubicación, datos de la
 * reserva). Todo lo interno o sensible (pagos, reembolsos, cancelaciones, cambios de fecha, quejas, emergencias)
 * y cualquier consulta que no reconozca se DERIVA al encargado de oficina: la respuesta trae derivar = true y
 * el chat pasa a modo humano. Nunca inventa datos: si no los tiene, deriva.
 * <p>
 * Es el punto de enganche del nivel 2 (un modelo de IA): se le llamaría solo cuando este bot deriva por no
 * reconocer la consulta, y con los mismos datos del hotel como contexto.
 */
public final class HotelBot {

    /** Id del hotel cuyos servicios, ubicación y lugares cercanos administra el rol Admin en la app. */
    private static final int ADMIN_HOTEL_ID = 1;

    private static final String CHECK_IN_TIME = "13:00";
    private static final String CHECK_OUT_TIME = "11:00";

    /** Lo que responde el bot y si hay que avisar a una persona. */
    public static final class Respuesta {
        public final String texto;
        public final boolean derivar;
        /** Por qué se derivó ("pago", "emergencia", "consulta no reconocida"...); null si no se derivó. */
        public final String motivo;

        Respuesta(String texto, boolean derivar, String motivo) {
            this.texto = texto;
            this.derivar = derivar;
            this.motivo = motivo;
        }
    }

    private HotelBot() {
    }

    private static Respuesta responde(String texto) {
        return new Respuesta(texto, false, null);
    }

    private static Respuesta deriva(String texto, String motivo) {
        return new Respuesta(texto, true, motivo);
    }

    /**
     * @param mensaje lo que escribió el huésped
     * @param reserva la reserva del chat (puede ser null)
     * @param huesped nombre del huésped (puede ser null)
     */
    public static Respuesta responder(String mensaje, Reservation reserva, String huesped) {
        String t = " " + limpiar(mensaje) + " ";
        Hotel hotel = reserva != null ? HotelRepository.findById(reserva.getHotelId()) : null;
        String hotelName = hotel != null ? hotel.getName() : "el hotel";
        String nombre = huesped != null && !huesped.trim().isEmpty() ? huesped.trim().split(" ")[0] : null;

        // ---- 1. Lo sensible se deriva siempre, antes de intentar responder ----
        if (tiene(t, "emergencia*", "urgente*", "urgencia*", "robo", "robaron", "accidente*", "medico*",
                "ambulancia", "enferm*", "incendio", "policia")) {
            return deriva("Entiendo que es urgente. Aviso ahora mismo al encargado de recepción para que te atienda. "
                    + "Si hay peligro inmediato, llama a emergencias (105 Policía, 116 Bomberos) y también puedes "
                    + "llamar al hotel con el ícono del teléfono de arriba.", "emergencia");
        }
        if (tiene(t, "queja*", "reclam*", "molest*", "indignad*", "inaceptable", "mal servicio")) {
            return deriva("Lamento lo ocurrido. Esto lo debe revisar el encargado de recepción; ya le avisé y "
                    + "te escribirá por aquí en breve.", "queja");
        }
        if (tiene(t, "reembols*", "devoluci*", "devolver*", "devuelv*", "cancel*", "anular*", "anulac*")) {
            return deriva("Las cancelaciones y reembolsos los gestiona el encargado de recepción. Ya le avisé y "
                    + "te responderá por aquí en breve.", "cancelación o reembolso");
        }
        if (tiene(t, "fecha*", "dia*", "noche*") && tiene(t, "cambi*", "modific*", "mover", "adelant*",
                "posterg*", "extend*", "alarg*", "amplia*", "quedar*")) {
            return deriva("Los cambios en las fechas de la reserva dependen de la disponibilidad, así que los "
                    + "revisa el encargado de recepción. Ya le avisé y te escribirá por aquí en breve.", "cambio de fechas");
        }
        if (tiene(t, "pago*", "pagu*", "pagar", "cobr*", "factur*", "boleta*", "tarjeta*", "tarifa*", "descuento*",
                "promocion*", "oferta*", "deposito*")) {
            return deriva("Los temas de pagos y tarifas los ve directamente el encargado de recepción. Ya le avisé "
                    + "y te responderá por aquí en breve.", "pagos o tarifas");
        }
        if (tiene(t, "encargado*", "gerente*", "administrador*", "recepcionista*", "operador*", "humano", "persona",
                "hablar con", "atienda*", "atiendan")) {
            return deriva("Claro, te comunico con el encargado de recepción. Ya le avisé y te escribirá por aquí "
                    + "en breve.", "pidió hablar con una persona");
        }

        // ---- 2. Lo automatizable ----
        if (tiene(t, "check in", "checkin", "ingreso*", "llegada", "llegar*", "entrada")) {
            if (tiene(t, "temprano", "antes", "madrugada", "early")) {
                return deriva("El ingreso anticipado depende de que la habitación esté lista, así que lo consulto con "
                        + "el encargado de recepción. Ya le avisé y te responderá por aquí.", "ingreso anticipado");
            }
            return responde("El check-in es a partir de las " + CHECK_IN_TIME + "."
                    + (reserva != null ? " Tu ingreso es el " + diaIngreso(reserva) + "." : ""));
        }
        if (tiene(t, "check out", "checkout", "salida", "salir*", "dejar la habitacion")) {
            if (tiene(t, "tarde", "despues", "late", "extender*", "mas tiempo")) {
                return deriva("Una salida más tarde depende de la ocupación del día, así que lo consulto con el "
                        + "encargado de recepción. Ya le avisé y te responderá por aquí.", "salida tardía");
            }
            return responde("El check-out es hasta las " + CHECK_OUT_TIME + "."
                    + (reserva != null ? " Tu salida es el " + diaSalida(reserva) + "." : ""));
        }
        if (reserva != null && tiene(t, "mi reserva", "codigo*", "cuantas noches", "que fechas", "mis fechas",
                "estado de mi reserva", "confirmada")) {
            return responde("Tu reserva " + reserva.getCode() + " en " + hotelName + ": " + reserva.getDateRange()
                    + " (" + reserva.getNights() + (reserva.getNights() == 1 ? " noche" : " noches") + "), "
                    + reserva.getGuests() + ". Estado: " + reserva.getStatusLabel() + ".");
        }
        if (tiene(t, "direccion*", "ubicacion*", "ubicad*", "donde esta*", "donde queda*", "como llegar*", "mapa")) {
            String direccion = direccion(hotel);
            if (direccion != null) {
                return responde(hotelName + " está en " + direccion + ". También puedes verlo en el mapa de los "
                        + "detalles de tu reserva.");
            }
        }
        if (tiene(t, "telefono*", "celular*", "llamar*", "numero*", "contacto*", "whatsapp")) {
            return responde("Puedes llamar al hotel con el ícono del teléfono que está arriba a la derecha de este chat.");
        }

        if (hotel != null) {
            Respuesta servicio = respuestaDeServicio(t, hotel.getId());
            if (servicio != null) return servicio;
        }
        if (hotel != null && hotel.getId() == ADMIN_HOTEL_ID) {
            if (tiene(t, "cerca*", "visitar", "turistic*", "lugares", "que hacer", "conocer")) {
                List<NearbyPlace> places = AdminHotelRepository.getPlaces();
                if (!places.isEmpty()) {
                    StringBuilder sb = new StringBuilder("Cerca del hotel puedes visitar:");
                    for (int i = 0; i < Math.min(3, places.size()); i++) {
                        NearbyPlace p = places.get(i);
                        sb.append("\n• ").append(p.getName()).append(" (").append(p.getDistance()).append(")");
                    }
                    return responde(sb.toString());
                }
            }
        }

        // Saludos y agradecimientos: solo si el mensaje no pidió nada más (por eso van al final)
        boolean corto = t.trim().split("\\s+").length <= 4;
        if (corto && tiene(t, "hola", "buenas", "buenos dias", "buenas tardes", "buenas noches", "hey")) {
            return responde("¡Hola" + (nombre != null ? ", " + nombre : "") + "! Soy el asistente virtual de "
                    + hotelName + ". Puedo ayudarte con horarios de check-in y check-out, servicios, ubicación y "
                    + "los datos de tu reserva. Para pagos o cambios te comunico con recepción.");
        }
        if (corto && tiene(t, "gracias", "muchas gracias", "ok", "okey", "perfecto", "genial", "listo", "vale")) {
            return responde("¡Con gusto! Si necesitas algo más, escríbeme.");
        }

        // ---- 3. No reconocida: nunca se inventa, se deriva ----
        return deriva("No tengo ese dato a mano, así que se lo paso al encargado de recepción. Ya le avisé y "
                + "te responderá por aquí en breve.", "consulta no reconocida");
    }

    // ---------- Servicios del hotel (datos que administra el rol Admin) ----------

    /** Palabra clave del huésped → fragmento del nombre del servicio. */
    private static final String[][] SERVICIOS = {
            {"wifi|internet|wi fi", "wifi"},
            {"desayuno*|buffet", "desayuno"},
            {"servicio al cuarto|room service|cena*|almuerzo*", "cuarto"},
            {"spa|masaje*|relajar*", "spa"},
            {"lavander*|lavar|ropa|planchad*", "lavander"},
            {"tour*|valle sagrado|excursion*", "tour"},
            {"transfer*|aeropuerto|taxi", "transfer"},
            {"piscina*|pileta|nadar", "piscina"},
    };

    private static Respuesta respuestaDeServicio(String t, int hotelId) {
        List<HotelService> servicios = com.example.hotelgo.data.HotelServiceRepository.getForHotel(hotelId);
        for (String[] regla : SERVICIOS) {
            if (!tiene(t, regla[0].split("\\|"))) continue;
            for (HotelService s : servicios) {
                if (limpiar(s.getName()).contains(regla[1])) {
                    String costo = s.isPaid() ? "Costo: S/ " + String.format(Locale.US, "%.0f", s.getPrice()) : "Sin costo adicional";
                    return responde(s.getName() + ": " + s.getDescription() + ". " + costo + ". "
                            + "Si quieres usarlo, dímelo y lo coordino con recepción.");
                }
            }
        }
        if (tiene(t, "servicio*", "ofrecen", "incluye*", "incluido*", "amenidad*", "comodidades")) {
            if (servicios.isEmpty()) return null;
            StringBuilder sb = new StringBuilder("Estos son los servicios del hotel:");
            for (HotelService s : servicios) {
                sb.append("\n• ").append(s.getName()).append(s.isPaid() ? "" : " (sin costo)");
            }
            sb.append("\nPregúntame por cualquiera para darte el detalle.");
            return responde(sb.toString());
        }
        return null;
    }

    // ---------- Utilidades ----------

    private static String direccion(Hotel hotel) {
        if (hotel == null) return null;
        // La dirección del hotel que administra el Admin se puede editar en la app
        return hotel.getId() == ADMIN_HOTEL_ID ? AdminHotelRepository.getAddress() : hotel.getAddress();
    }

    private static String diaIngreso(Reservation r) {
        return Reservation.formatRange(r.getCheckInDate(), r.getCheckInDate());
    }

    private static String diaSalida(Reservation r) {
        return Reservation.formatRange(r.getCheckOutDate(), r.getCheckOutDate());
    }

    /** Minúsculas, sin tildes ni signos: "¿Check-in temprano?" → "check in temprano". */
    static String limpiar(String texto) {
        if (texto == null) return "";
        String sinTildes = Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return sinTildes.replaceAll("[^a-z0-9ñ ]", " ").replaceAll("\\s+", " ").trim();
    }

    /**
     * ¿El texto (ya limpio y con espacios en los extremos) contiene alguna de las palabras o frases?
     * Una palabra que termina en * coincide por prefijo ("cancel*" → cancelar, cancelación); las demás
     * coinciden como palabra completa, para que "spa" no se active dentro de "espacio".
     */
    private static boolean tiene(String t, String... claves) {
        for (String clave : claves) {
            if (clave.endsWith("*")) {
                if (t.contains(" " + clave.substring(0, clave.length() - 1))) return true;
            } else if (t.contains(" " + clave + " ")) {
                return true;
            }
        }
        return false;
    }
}
