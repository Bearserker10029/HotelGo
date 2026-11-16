package com.example.hotelgo.model;

import com.google.gson.annotations.SerializedName;

/**
 * DTO / Modelo del perfil del taxista devuelto por la API REST
 * (GET /api/taxistas/me y GET /api/taxistas/{id}).
 */
public class DriverAccount {

    @SerializedName("id")
    public Long id;

    @SerializedName("nombres")
    public String firstName;

    @SerializedName("apellidos")
    public String lastName;

    @SerializedName("tipoDocumento")
    public String documentType;     // DNI, Pasaporte, Carnet de extranjería

    @SerializedName("numeroDocumento")
    public String documentNumber;

    @SerializedName("fechaNacimiento")
    public String birthDate;

    @SerializedName("correoElectronico")
    public String email;

    @SerializedName("telefono")
    public String phone;

    @SerializedName("domicilio")
    public String address;

    @SerializedName("fotoUrl")
    public String photoUrl;

    @SerializedName("placaAuto")
    public String vehiclePlate;

    @SerializedName("fotoAutoUrl")
    public String vehiclePhotoUrl;

    @SerializedName("estado")
    public String status;           // "PENDIENTE" | "HABILITADO" | "DESHABILITADO"

    @SerializedName("fechaRegistro")
    public String registeredAt;

    @SerializedName("valoracionPromedio")
    public Double ratingAverage;    // puede ser null

    public DriverAccount() {
        // Constructor vacío requerido por Gson
    }

    public DriverAccount(Long id, String firstName, String lastName, String documentType,
                         String documentNumber, String birthDate, String email, String phone,
                         String address, String photoUrl, String vehiclePlate,
                         String vehiclePhotoUrl, String status, String registeredAt,
                         Double ratingAverage) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.documentType = documentType;
        this.documentNumber = documentNumber;
        this.birthDate = birthDate;
        this.email = email;
        this.phone = phone;
        this.address = address;
        this.photoUrl = photoUrl;
        this.vehiclePlate = vehiclePlate;
        this.vehiclePhotoUrl = vehiclePhotoUrl;
        this.status = status;
        this.registeredAt = registeredAt;
        this.ratingAverage = ratingAverage;
    }

    public String getFullName() {
        String n = firstName != null ? firstName : "";
        String a = lastName != null ? lastName : "";
        return (n + " " + a).trim();
    }
}
