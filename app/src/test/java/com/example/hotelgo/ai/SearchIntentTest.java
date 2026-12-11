package com.example.hotelgo.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.example.hotelgo.client.SearchCriteria;

import org.junit.Before;
import org.junit.Test;

/** Contrato JSON entre Gemini y la app (con respuestas simuladas: no se llama a la IA). */
public class SearchIntentTest {

    @Before
    public void reset() {
        SearchCriteria.apply("", 2, 0, 0, SearchCriteria.SORT_NONE);
    }

    private static void apply(String json) throws Exception {
        SearchIntent.parse(json).applyToCriteria();
    }

    @Test
    public void fraseDeSurco_seConvierteEnFiltros() throws Exception {
        apply("{\"intent\":\"search\",\"location\":\"Surco\",\"adults\":2,\"children\":1,\"pets\":1,"
                + "\"sort\":\"best_rated\"}");
        assertEquals("Surco", SearchCriteria.getLocation());
        assertEquals(2, SearchCriteria.getAdults());
        assertEquals(1, SearchCriteria.getChildren());
        assertEquals(1, SearchCriteria.getPets());
        assertEquals(SearchCriteria.SORT_BEST_RATED, SearchCriteria.getSort());
    }

    @Test
    public void campoAusente_conserva_y_ceroExplicito_borra() throws Exception {
        SearchCriteria.apply("Surco", 2, 1, 1, SearchCriteria.SORT_PRICE_ASC);
        apply("{\"intent\":\"search\",\"pets\":0}");
        assertEquals(0, SearchCriteria.getPets());
        assertEquals(1, SearchCriteria.getChildren());
        assertEquals("Surco", SearchCriteria.getLocation());
        assertEquals(SearchCriteria.SORT_PRICE_ASC, SearchCriteria.getSort());
    }

    @Test
    public void actualizacionesParciales() throws Exception {
        SearchCriteria.apply("Surco", 2, 1, 1, SearchCriteria.SORT_BEST_RATED);
        apply("{\"intent\":\"search\",\"adults\":4}");
        apply("{\"intent\":\"search\",\"location\":\"Miraflores\"}");
        assertEquals("Miraflores", SearchCriteria.getLocation());
        assertEquals(4, SearchCriteria.getAdults());
        assertEquals(1, SearchCriteria.getChildren());
        apply("{\"intent\":\"search\",\"location\":\"*\"}");
        assertEquals("", SearchCriteria.getLocation());
    }

    @Test
    public void jsonInvalido_lanzaSinTocarFiltros() {
        for (String json : new String[]{null, "", "hola", "[1]", "{}", "{\"intent\":\"comprar\"}",
                "{\"intent\":\"search\",\"adults\":\"dos\"}", "{\"intent\":\"search\",\"adults\":1.5}",
                "{\"intent\":\"search\",\"location\":7}"}) {
            assertThrows(json, SearchIntent.InvalidResponseException.class, () -> SearchIntent.parse(json));
        }
        assertEquals(2, SearchCriteria.getAdults());
    }

    @Test
    public void fueraDeRango_pideAclaracion() throws Exception {
        for (String json : new String[]{"{\"intent\":\"search\",\"adults\":0}",
                "{\"intent\":\"search\",\"adults\":50}", "{\"intent\":\"search\",\"children\":-1}",
                "{\"intent\":\"search\",\"pets\":9}"}) {
            SearchIntent intent = SearchIntent.parse(json);
            assertFalse(json, intent.isSearch());
            intent.applyToCriteria();
        }
        assertEquals(2, SearchCriteria.getAdults());
        assertEquals(0, SearchCriteria.getPets());
    }

    @Test
    public void camposInventadosPorLaIa_seIgnoran() throws Exception {
        SearchIntent intent = SearchIntent.parse("{\"intent\":\"search\",\"hotelId\":99,"
                + "\"hotelName\":\"Falso\",\"price\":1}");
        assertTrue(intent.isSearch());
        assertNull(intent.location);
    }
}
