package com.example.hotelgo.admin.viewmodel;

import android.net.Uri;

import androidx.lifecycle.ViewModel;

import com.example.hotelgo.data.RoomRepository;
import com.example.hotelgo.model.Room;

import java.util.ArrayList;
import java.util.List;

/**
 * Estado compartido del wizard de registro/edición de habitación.
 * Lo usan el host y los 3 fragmentos de paso con scope de activity.
 */
public class AdminRoomFormViewModel extends ViewModel {

    private String roomId; // label "Hab. NNN" en modo edición, null en alta
    private String numero = "";
    private String tipo = RoomRepository.ADMIN_ROOM_TYPES[0];
    private int adultos = 2;
    private int ninos = 0;
    private int area = 0;
    private int precioBase = 0;
    private int precioNocheExtra = 0;
    private int impuestos = 18;
    private final List<Uri> fotos = new ArrayList<>();

    public boolean isEdicion() { return roomId != null; }

    public String getRoomId() { return roomId; }

    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public int getAdultos() { return adultos; }
    public void setAdultos(int adultos) { this.adultos = adultos; }

    public int getNinos() { return ninos; }
    public void setNinos(int ninos) { this.ninos = ninos; }

    public int getArea() { return area; }
    public void setArea(int area) { this.area = area; }

    public int getPrecioBase() { return precioBase; }
    public void setPrecioBase(int precioBase) { this.precioBase = precioBase; }

    public int getPrecioNocheExtra() { return precioNocheExtra; }
    public void setPrecioNocheExtra(int precioNocheExtra) { this.precioNocheExtra = precioNocheExtra; }

    public int getImpuestos() { return impuestos; }
    public void setImpuestos(int impuestos) { this.impuestos = impuestos; }

    public List<Uri> getFotos() { return fotos; }

    public void agregarFotos(List<Uri> nuevas) { fotos.addAll(nuevas); }

    public void quitarFoto(int posicion) { fotos.remove(posicion); }

    /** Precarga los datos de la habitación existente (match por label/numero). */
    public void cargar(String roomId) {
        for (Room r : RoomRepository.getAdminRooms()) {
            if (r.getNumero().equalsIgnoreCase(roomId)) {
                this.roomId = r.getNumero();
                this.numero = r.getNumero().replace("Hab. ", "");
                this.tipo = r.getTipo();
                this.adultos = r.getAdultos();
                this.ninos = r.getNinos();
                this.area = r.getArea();
                this.precioBase = parsePrecio(r.getPrecio());
                return;
            }
        }
    }

    private static int parsePrecio(String precio) {
        try {
            // Formato guardado: "S/ 280"
            return Integer.parseInt(precio.replace("S/ ", "").trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
