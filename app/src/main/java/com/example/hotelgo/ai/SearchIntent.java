package com.example.hotelgo.ai;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.hotelgo.client.SearchCriteria;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

/**
 * Lo que Gemini entendió del mensaje. Un campo null significa "no se mencionó" (se conserva el criterio
 * anterior); un cero es un valor explícito. Gemini solo aporta filtros: nunca hoteles, precios ni disponibilidad,
 * y cualquier campo desconocido se ignora.
 */
public final class SearchIntent {

    public static final String SEARCH = "search";
    public static final String CLARIFY = "clarify";
    /** Valor de location cuando el cliente pide quitar la ubicación. */
    public static final String ANYWHERE = "*";

    private static final int MAX_TEXT = 300;

    public final String intent;
    @Nullable public final String location;
    @Nullable public final Integer adults;
    @Nullable public final Integer children;
    @Nullable public final Integer pets;
    /** Constante SearchCriteria.SORT_* o null. */
    @Nullable public final Integer sort;
    @Nullable public final String clarification;

    private SearchIntent(String intent, String location, Integer adults, Integer children, Integer pets,
                         Integer sort, String clarification) {
        this.intent = intent;
        this.location = location;
        this.adults = adults;
        this.children = children;
        this.pets = pets;
        this.sort = sort;
        this.clarification = clarification;
    }

    public boolean isSearch() { return SEARCH.equals(intent); }

    /** La respuesta de Gemini no cumple el contrato. */
    public static final class InvalidResponseException extends Exception {
        InvalidResponseException(String message) { super(message); }
    }

    /**
     * @throws InvalidResponseException JSON mal formado o con tipos incorrectos.
     *                                  Un valor fuera de rango no lanza: devuelve una petición de aclaración.
     */
    @NonNull
    public static SearchIntent parse(@Nullable String json) throws InvalidResponseException {
        if (json == null || json.trim().isEmpty()) throw new InvalidResponseException("respuesta vacía");
        JsonObject o;
        try {
            JsonElement root = JsonParser.parseString(json);
            if (!root.isJsonObject()) throw new InvalidResponseException("no es un objeto JSON");
            o = root.getAsJsonObject();
        } catch (JsonParseException e) {
            throw new InvalidResponseException("JSON mal formado");
        }
        String intent = string(o, "intent");
        if (!SEARCH.equals(intent) && !CLARIFY.equals(intent)) {
            throw new InvalidResponseException("intent desconocido");
        }
        if (CLARIFY.equals(intent)) return clarify(string(o, "clarification"));

        Integer adults = integer(o, "adults");
        Integer children = integer(o, "children");
        Integer pets = integer(o, "pets");
        if (outside(adults, 1, SearchCriteria.MAX_ADULTS) || outside(children, 0, SearchCriteria.MAX_CHILDREN)
                || outside(pets, 0, SearchCriteria.MAX_PETS)) {
            return clarify("Puedo buscar de 1 a " + SearchCriteria.MAX_ADULTS + " adultos, hasta "
                    + SearchCriteria.MAX_CHILDREN + " niños y hasta " + SearchCriteria.MAX_PETS
                    + " mascotas. ¿Cuántos viajan?");
        }
        String location = string(o, "location");
        if (location != null) {
            location = location.trim();
            if (location.isEmpty()) location = null;
            else if (location.length() > 80) throw new InvalidResponseException("ubicación demasiado larga");
        }
        Integer sort = null;
        String order = string(o, "sort");
        if ("best_rated".equals(order)) sort = SearchCriteria.SORT_BEST_RATED;
        else if ("price_asc".equals(order)) sort = SearchCriteria.SORT_PRICE_ASC;
        else if ("price_desc".equals(order)) sort = SearchCriteria.SORT_PRICE_DESC;
        return new SearchIntent(SEARCH, location, adults, children, pets, sort, null);
    }

    private static SearchIntent clarify(String question) {
        String text = question == null || question.trim().isEmpty()
                ? "No te entendí bien. Prueba, por ejemplo: \"Busco un hotel en Surco para 2 adultos y 1 niño\"."
                : question.trim();
        if (text.length() > MAX_TEXT) text = text.substring(0, MAX_TEXT);
        return new SearchIntent(CLARIFY, null, null, null, null, null, text);
    }

    /** Escribe en los criterios compartidos solo lo que el cliente mencionó. */
    public void applyToCriteria() {
        if (!isSearch()) return;
        String newLocation = location == null ? SearchCriteria.getLocation()
                : ANYWHERE.equals(location) ? "" : location;
        int newSort = sort != null ? sort
                : SearchCriteria.getSort() == SearchCriteria.SORT_NONE ? SearchCriteria.SORT_BEST_RATED
                : SearchCriteria.getSort();
        SearchCriteria.apply(newLocation,
                adults != null ? adults : SearchCriteria.getAdults(),
                children != null ? children : SearchCriteria.getChildren(),
                pets != null ? pets : SearchCriteria.getPets(), newSort);
    }

    private static boolean outside(Integer value, int min, int max) {
        return value != null && (value < min || value > max);
    }

    private static String string(JsonObject o, String key) throws InvalidResponseException {
        JsonElement e = o.get(key);
        if (e == null || e.isJsonNull()) return null;
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString()) {
            throw new InvalidResponseException(key + " debe ser texto");
        }
        return e.getAsString();
    }

    private static Integer integer(JsonObject o, String key) throws InvalidResponseException {
        JsonElement e = o.get(key);
        if (e == null || e.isJsonNull()) return null;
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) {
            throw new InvalidResponseException(key + " debe ser un número");
        }
        double value = e.getAsDouble();
        if (value != Math.rint(value) || Math.abs(value) > 1000) {
            throw new InvalidResponseException(key + " debe ser un entero");
        }
        return (int) value;
    }
}
