package com.example.hotelgo.model;

public class Hotel {
    private int id;
    private String name;
    private String city;
    private float rating;
    private int reviews;
    private String address;
    private String description;
    private String imageUrl; // foto por URL https; si falta o no carga se muestra el degradado
    private double latitude;
    private double longitude;
    private boolean petsAllowed;
    private boolean childrenAllowed;
    private boolean accessible;
    private boolean taxiPetsAllowed;
    private boolean taxiChildrenAllowed;
    private boolean taxiAccessible;
    private double taxiMinAmount;
    /** Traslados que ofrece gratis el hotel. null = valor por defecto (salida sí, llegada no). */
    private Boolean taxiIda;
    private Boolean taxiVuelta;
    private String phone;
    /** "Activo", "Pendiente" o "Suspendido" (hoteles/{id}.estado); null o "Activo" = visible para el cliente. */
    private String estado;
    private java.util.List<Season> seasons = new java.util.ArrayList<>();

    /** Temporadas con tarifa especial; nunca null (la caché antigua no las traía). */
    public java.util.List<Season> getSeasons() { return seasons == null ? new java.util.ArrayList<>() : seasons; }
    public void setSeasons(java.util.List<Season> seasons) {
        this.seasons = seasons == null ? new java.util.ArrayList<>() : new java.util.ArrayList<>(seasons);
    }

    public Hotel(int id, String name, String city, float rating, int reviews, String address, String description,
                 double latitude, double longitude) {
        this.id = id;
        this.name = name;
        this.city = city;
        this.rating = rating;
        this.reviews = reviews;
        this.address = address;
        this.description = description;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public int getId() { return id; }
    public String getName() { return name == null ? "" : name; }
    public String getCity() { return city == null ? "" : city; }
    public float getRating() { return rating; }
    public int getReviews() { return reviews; }
    /** Valoración y conteo calculados a partir de las reseñas reales del hotel. */
    public void setReviewStats(float rating, int reviews) {
        this.rating = rating;
        this.reviews = reviews;
    }
    public String getAddress() { return address == null ? "" : address; }
    public void setDescription(String description) { this.description = description; }
    /** Teléfono del hotel que marca el cliente desde el chat; vacío si el admin aún no lo registró. */
    public String getPhone() { return phone == null ? "" : phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getDescription() { return description == null ? "" : description; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public boolean isPetsAllowed() { return petsAllowed; }
    public void setPetsAllowed(boolean value) { petsAllowed = value; }
    public boolean isChildrenAllowed() { return childrenAllowed; }
    public void setChildrenAllowed(boolean value) { childrenAllowed = value; }
    public boolean isAccessible() { return accessible; }
    public void setAccessible(boolean value) { accessible = value; }
    public boolean isTaxiPetsAllowed() { return taxiPetsAllowed; }
    public void setTaxiPetsAllowed(boolean value) { taxiPetsAllowed = value; }
    public boolean isTaxiChildrenAllowed() { return taxiChildrenAllowed; }
    public void setTaxiChildrenAllowed(boolean value) { taxiChildrenAllowed = value; }
    public boolean isTaxiAccessible() { return taxiAccessible; }
    public void setTaxiAccessible(boolean value) { taxiAccessible = value; }
    /** Llegada: del aeropuerto al hotel. */
    public boolean isTaxiIda() { return Boolean.TRUE.equals(taxiIda); }
    public void setTaxiIda(Boolean value) { taxiIda = value; }
    /** Salida: del hotel al aeropuerto. */
    public boolean isTaxiVuelta() { return !Boolean.FALSE.equals(taxiVuelta); }
    public void setTaxiVuelta(Boolean value) { taxiVuelta = value; }
    /** Precio del traslado cuando no es gratis; 0 = el hotel no lo ofrece pagado. */
    private double taxiPrice;
    public double getTaxiPrice() { return taxiPrice; }
    public void setTaxiPrice(double value) { taxiPrice = value; }
    public double getTaxiMinAmount() { return taxiMinAmount; }
    public void setTaxiMinAmount(double value) { taxiMinAmount = value; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    /** Visible en la búsqueda y en el inicio del cliente: ningún hotel sin activar aparece como reservable. */
    public boolean isVisibleParaCliente() { return estado == null || "Activo".equalsIgnoreCase(estado); }
}
