package rpg.patrones.diferida;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * LAZY INITIALIZATION — <b>Recurso costoso</b>.
 *
 * <p>El mapa del reino tarda en crearse: hay que cartografiar
 * {@value #LADO} × {@value #LADO} casillas de terreno y situar los lugares
 * importantes. Muchas partidas terminan sin que el jugador abra el mapa, así
 * que no conviene generarlo al empezar.</p>
 *
 * <p>Esta clase no sabe nada de inicialización diferida: solo sabe
 * {@linkplain #generar() generarse}. Quien decide <i>cuándo</i> hacerlo es
 * {@link Diferido}, dentro de {@link Partida}.</p>
 */
public final class MapaDelReino {

    /** Lado del mapa en casillas (el mapa es cuadrado). */
    public static final int LADO = 200;

    /** Semilla fija: el mapa generado es siempre el mismo. */
    private static final long SEMILLA = 1994L;

    private final int casillasCartografiadas;
    private final int casillasDeMontania;
    private final Map<String, String> lugares;

    /** Constructor privado: el mapa se crea con {@link #generar()}. */
    private MapaDelReino(int casillasCartografiadas, int casillasDeMontania, Map<String, String> lugares) {
        this.casillasCartografiadas = casillasCartografiadas;
        this.casillasDeMontania = casillasDeMontania;
        this.lugares = lugares;
    }

    /**
     * Genera el mapa completo (operación costosa): recorre todas las casillas
     * del terreno y registra los lugares del reino.
     *
     * @return un mapa nuevo
     */
    public static MapaDelReino generar() {
        Random terreno = new Random(SEMILLA);
        int casillas = 0;
        int montanias = 0;
        for (int fila = 0; fila < LADO; fila++) {
            for (int columna = 0; columna < LADO; columna++) {
                int altura = terreno.nextInt(100);
                casillas++;
                if (altura >= 85) {
                    montanias++;
                }
            }
        }

        Map<String, String> lugares = new LinkedHashMap<>();
        lugares.put("aldea", "Aldea del Roble: casilla (20, 35), al sur del río");
        lugares.put("capital", "Capital del Reino: casilla (100, 100), en el centro del mapa");
        lugares.put("bosque", "Bosque Sombrío: casilla (60, 150), al oeste de la capital");
        lugares.put("volcan", "Volcán Ardiente: casilla (180, 40), en el extremo noreste");
        return new MapaDelReino(casillas, montanias, Map.copyOf(lugares));
    }

    /**
     * Busca un lugar en el mapa (sin distinguir mayúsculas).
     *
     * @param lugar nombre corto del lugar: {@code aldea}, {@code capital}, {@code bosque} o {@code volcan}
     * @return la ubicación, o vacío si el lugar no aparece en el mapa
     * @throws IllegalArgumentException si no se indica ningún lugar
     */
    public Optional<String> buscar(String lugar) {
        if (lugar == null || lugar.isBlank()) {
            throw new IllegalArgumentException("Indica qué lugar quieres buscar en el mapa.");
        }
        return Optional.ofNullable(lugares.get(lugar.trim().toLowerCase(Locale.ROOT)));
    }

    /** @return número de casillas de terreno que tiene el mapa */
    public int obtenerCasillasCartografiadas() {
        return casillasCartografiadas;
    }

    /** @return número de casillas que son montaña */
    public int obtenerCasillasDeMontania() {
        return casillasDeMontania;
    }

    /** @return nombres cortos de los lugares del mapa, en orden alfabético */
    public List<String> obtenerLugares() {
        return lugares.keySet().stream().sorted().toList();
    }
}
