package com.example.hotelgo.model;

/** Valoración que el cliente registra al hacer checkout. */
public class Review {
    private int id;
    private int hotelId;
    private String author;
    private int rating;
    private String date;
    private String stay;
    private String comment;

    public Review(int id, int hotelId, String author, int rating, String date, String stay, String comment) {
        this.id = id;
        this.hotelId = hotelId;
        this.author = author;
        this.rating = rating;
        this.date = date;
        this.stay = stay;
        this.comment = comment;
    }

    private String photo;      // imagen incrustada ("data:image/jpeg;base64,...") o URL; null si no tiene
    private String hotelReply; // respuesta del hotel; null si todavía no respondió

    private String isoDate;    // "yyyy-MM-dd": para agrupar por mes en las estadísticas del admin

    public String getIsoDate() { return isoDate; }
    public void setIsoDate(String isoDate) { this.isoDate = isoDate; }

    public String getPhoto() { return photo; }
    public void setPhoto(String photo) { this.photo = photo; }
    public String getHotelReply() { return hotelReply; }
    public void setHotelReply(String hotelReply) { this.hotelReply = hotelReply; }

    public String getInitials() {
        String[] parts = author.trim().split("\\s+");
        String initials = parts[0].substring(0, 1);
        if (parts.length > 1) initials += parts[1].substring(0, 1);
        return initials.toUpperCase();
    }

    public int getId() { return id; }
    public int getHotelId() { return hotelId; }
    public String getAuthor() { return author; }
    public int getRating() { return rating; }
    public String getDate() { return date; }
    public String getStay() { return stay; }
    public String getComment() { return comment; }
}
