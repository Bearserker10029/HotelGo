package com.example.hotelgo.model;

/** Texto que el cliente guarda en el almacenamiento interno (se serializa a JSON con Gson). */
public class TextoGuardado {

    private final String texto;
    private final long guardadoEn;

    public TextoGuardado(String texto, long guardadoEn) {
        this.texto = texto;
        this.guardadoEn = guardadoEn;
    }

    public String getTexto() {
        return texto;
    }

    public long getGuardadoEn() {
        return guardadoEn;
    }
}
