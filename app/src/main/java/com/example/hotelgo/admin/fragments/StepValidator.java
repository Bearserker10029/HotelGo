package com.example.hotelgo.admin.fragments;

/** Contrato de validación de los pasos del wizard de habitaciones. */
public interface StepValidator {

    /** Valida los campos del paso; si falla marca los errores en la UI y retorna false. */
    boolean validate();
}
