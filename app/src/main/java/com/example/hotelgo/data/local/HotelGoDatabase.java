package com.example.hotelgo.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {DriverTripEntity.class}, version = 2, exportSchema = false)
public abstract class HotelGoDatabase extends RoomDatabase {

    private static volatile HotelGoDatabase instance;

    public abstract DriverTripDao driverTripDao();

    public static HotelGoDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (HotelGoDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(context.getApplicationContext(),
                            HotelGoDatabase.class, "hotelgo.db")
                            // Al subir la versión se recrea la base; los datos de ejemplo se vuelven a cargar
                            .fallbackToDestructiveMigration(true)
                            .build();
                }
            }
        }
        return instance;
    }
}
