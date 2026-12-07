package rpg.patrones.diferida;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * LAZY INITIALIZATION — <b>Cliente / propietario del recurso</b>.
 *
 * <p><b>Problema:</b> si la partida generara el {@link MapaDelReino} en su
 * constructor, todos los jugadores pagarían el costo al empezar, incluso los
 * que nunca abren el mapa.</p>
 *
 * <p><b>Solución:</b> la partida guarda un {@link Diferido} del mapa. El mapa
 * se genera la <b>primera vez</b> que el jugador lo consulta y después se
 * <b>reutiliza</b> el mismo.</p>
 */
public final class Partida {

    private final String heroe;
    private final Diferido<MapaDelReino> mapa;
    private int pasosExplorados;

    /**
     * Empieza una partida. <b>No genera el mapa.</b>
     *
     * @param heroe nombre del héroe
     * @throws IllegalArgumentException si el nombre está vacío
     */
    public Partida(String heroe) {
        this(heroe, MapaDelReino::generar);
    }

    /**
     * Empieza una partida indicando cómo se generará el mapa cuando haga
     * falta (útil para contar cuántas veces se genera). <b>No genera el mapa.</b>
     *
     * @param heroe           nombre del héroe
     * @param generadorDeMapa código que genera el mapa
     * @throws IllegalArgumentException si el nombre está vacío
     * @throws NullPointerException     si no se indica el generador
     */
    public Partida(String heroe, Supplier<MapaDelReino> generadorDeMapa) {
        if (heroe == null || heroe.isBlank()) {
            throw new IllegalArgumentException("La partida necesita el nombre del héroe.");
        }
        Objects.requireNonNull(generadorDeMapa, "Se necesita un generador de mapa.");
        this.heroe = heroe.trim();
        this.mapa = new Diferido<>(generadorDeMapa);
    }

    /**
     * El héroe avanza por el mundo. <b>No necesita el mapa.</b>
     *
     * @return mensaje con el avance
     */
    public String explorar() {
        pasosExplorados++;
        return heroe + " explora el camino (tramo " + pasosExplorados + ") sin abrir el mapa";
    }

    /**
     * Caso de uso: consultar un lugar en el mapa. La primera llamada genera
     * el mapa; las siguientes reutilizan el mismo.
     *
     * @param lugar lugar que se busca
     * @return la ubicación del lugar o un aviso de que no aparece en el mapa
     * @throws IllegalArgumentException si no se indica ningún lugar
     */
    public String consultarMapa(String lugar) {
        if (lugar == null || lugar.isBlank()) {
            throw new IllegalArgumentException("Indica qué lugar quieres buscar en el mapa.");
        }
        MapaDelReino mapaDelReino = mapa.obtener(); // aquí puede ocurrir la inicialización
        return mapaDelReino.buscar(lugar)
                .orElse("«" + lugar.trim() + "» no aparece en el mapa. Lugares conocidos: "
                        + String.join(", ", mapaDelReino.obtenerLugares()));
    }

    /**
     * Devuelve el mapa, generándolo si todavía no existe.
     *
     * @return el mapa de la partida (siempre la misma instancia)
     */
    public MapaDelReino obtenerMapa() {
        return mapa.obtener();
    }

    /** @return {@code true} si el mapa ya fue generado */
    public boolean mapaYaGenerado() {
        return mapa.estaInicializado();
    }

    /** @return nombre del héroe */
    public String obtenerHeroe() {
        return heroe;
    }

    /** @return tramos de camino explorados */
    public int obtenerPasosExplorados() {
        return pasosExplorados;
    }
}
