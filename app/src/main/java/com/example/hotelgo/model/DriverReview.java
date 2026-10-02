package com.example.hotelgo.model;

public class DriverReview {
    private final String passengerName;
    private final String tripCode;
    private final int rating;
    private final String comment;
    private final String date;
    private final String destination;

    public DriverReview(String passengerName, String tripCode, int rating,
                        String comment, String date, String destination) {
        this.passengerName = passengerName;
        this.tripCode      = tripCode;
        this.rating        = rating;
        this.comment       = comment;
        this.date          = date;
        this.destination   = destination;
    }

    public String getPassengerName() { return passengerName; }
    public String getTripCode()      { return tripCode; }
    public int    getRating()        { return rating; }
    public String getComment()       { return comment; }
    public String getDate()          { return date; }
    public String getDestination()   { return destination; }
}
