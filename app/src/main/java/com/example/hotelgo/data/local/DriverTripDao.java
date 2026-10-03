package com.example.hotelgo.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface DriverTripDao {

    @Insert
    void insert(DriverTripEntity trip);

    @Insert
    void insertAll(List<DriverTripEntity> trips);

    @Query("SELECT * FROM driver_trips ORDER BY finished_at DESC")
    LiveData<List<DriverTripEntity>> getAll();

    @Query("SELECT COUNT(*) FROM driver_trips")
    int count();
}
