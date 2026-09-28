package com.example.hotelgo.data;

import com.example.hotelgo.model.User;
import java.util.Arrays;
import java.util.List;

public class UserRepository {

    private static final List<User> usuarios = Arrays.asList(
            new User("Rodrigo Huamán", "rodrigo@email.com", "Cliente", true),
            new User("Carmen Solís", "carmen@kunturwasi.com", "Admin Hotel", true),
            new User("Carlos Quispe", "carlos.q@email.com", "Taxista", true),
            new User("Lucía Fernández", "lucia.f@email.com", "Cliente", true),
            new User("Manuel Torres", "manuel.t@email.com", "Admin Hotel", false),
            new User("Rosa Mamani", "rosa.m@email.com", "Cliente", true)
    );

    public static List<User> getUsers() {
        return usuarios;
    }
}