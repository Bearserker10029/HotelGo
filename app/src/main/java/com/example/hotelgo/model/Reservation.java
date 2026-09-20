package com.example.hotelgo.model;

public class Reservation {
    public static final String PENDING = "Pending";
    public static final String CONFIRMED = "Confirmed";
    public static final String COMPLETED = "Completed";

    private int id;
    private int hotelId;
    private int roomId;
    private String guests;
    private String status;
    private String checkIn;
    private String checkOut;
    private String code;

    public Reservation(int id, int hotelId, int roomId, String guests, String status, String checkIn, String checkOut, String code) {
        this.id = id;
        this.hotelId = hotelId;
        this.roomId = roomId;
        this.guests = guests;
        this.status = status;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.code = code;
    }

    public int getId() { return id; }
    public int getHotelId() { return hotelId; }
    public int getRoomId() { return roomId; }
    public String getGuests() { return guests; }
    public String getStatus() { return status; }
    public String getCheckIn() { return checkIn; }
    public String getCheckOut() { return checkOut; }
    public String getCode() { return code; }
}
