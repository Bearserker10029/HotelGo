package com.example.hotelgo.data.local;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

/** Viaje finalizado por el taxista, guardado en la tabla driver_trips. */
@Entity(tableName = "driver_trips")
public class DriverTripEntity {

    @PrimaryKey(autoGenerate = true)
    public int id;

    @NonNull
    @ColumnInfo(name = "code")
    public String code = "";

    @NonNull
    @ColumnInfo(name = "route")
    public String route = "";

    @ColumnInfo(name = "amount")
    public double amount;

    @ColumnInfo(name = "finished_at")
    public long finishedAt;

    public DriverTripEntity() {}

    @Ignore
    public DriverTripEntity(@NonNull String code, @NonNull String route, double amount, long finishedAt) {
        this.code = code;
        this.route = route;
        this.amount = amount;
        this.finishedAt = finishedAt;
    }
}
