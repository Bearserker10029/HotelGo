package com.example.hotelgo.data;

import com.example.hotelgo.model.User;
import com.example.hotelgo.superadmin.ChipFilter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class UserRepository {

    private static final List<User> usuarios = Arrays.asList(
            new User(1, "Rodrigo Huamán", "rodrigo@email.com", "Cliente", true,
                    null, "12 Mar 2025", "Hace 2 horas"),
            new User(2, "Carmen Solís", "carmen@kunturwasi.com", "Admin Hotel", true,
                    "Kuntur Wasi Boutique", "20 Ene 2024", "Hace 5 minutos"),
            new User(3, "Carlos Quispe", "carlos.q@email.com", "Taxista", true,
                    null, "05 Jun 2025", "Hace 1 hora"),
            new User(4, "Lucía Fernández", "lucia.f@email.com", "Cliente", true,
                    null, "28 Jul 2025", "Ayer"),
            new User(5, "Manuel Torres", "manuel.t@email.com", "Admin Hotel", false,
                    "Tierra Viva Piura", "14 Nov 2024", "Hace 3 semanas"),
            new User(6, "Rosa Mamani", "rosa.m@email.com", "Cliente", true,
                    null, "02 Sep 2026", "Hace 4 días")
    );

    public static List<User> getUsers() {
        return usuarios;
    }

    /**
     * Filtro de la lista de usuarios: por rol ("Cliente", "Admin Hotel", "Taxista"; null = todos)
     * y por texto en nombre o correo.
     */
    public static List<User> filter(String query, String rol) {
        String q = ChipFilter.normalize(query);
        List<User> result = new ArrayList<>();
        for (User u : usuarios) {
            if ((rol == null || rol.equals(u.getRol())) && ChipFilter.matches(q, u.getNombre(), u.getEmail())) {
                result.add(u);
            }
        }
        return result;
    }

    public static User findById(int id) {
        for (User u : usuarios) {
            if (u.getId() == id) return u;
        }
        return usuarios.get(0);
    }
}
