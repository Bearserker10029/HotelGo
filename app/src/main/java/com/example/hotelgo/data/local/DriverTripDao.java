package com.example.hotelgo.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface DriverTripDao {

    // IGNORE: si el mismo viaje se finaliza dos veces no se duplica en el historial
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insert(DriverTripEntity trip);

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    void insertAll(List<DriverTripEntity> trips);

    @Query("SELECT * FROM driver_trips ORDER BY finished_at DESC")
    LiveData<List<DriverTripEntity>> getAll();

    @Query("SELECT COUNT(*) FROM driver_trips")
    int count();

    /** Códigos de viajes ya finalizados (para no volver a ofrecerlos en Inicio). */
    @Query("SELECT code FROM driver_trips")
    LiveData<List<String>> getFinishedCodes();

    /** Solo desde un hilo de fondo (p. ej. el Worker). */
    @Query("SELECT COUNT(*) FROM driver_trips WHERE code = :code")
    int countByCode(String code);

    @Query("DELETE FROM driver_trips")
    void deleteAll();
}
