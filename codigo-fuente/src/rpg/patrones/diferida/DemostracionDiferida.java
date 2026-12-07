package rpg.patrones.diferida;

import rpg.utilidades.Consola;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * Demostración del caso de uso de Lazy Initialization:
 * <b>"Consultar el mapa del reino"</b>.
 *
 * <p>Muestra <b>cuándo</b> ocurre la inicialización (en la primera consulta,
 * no al empezar la partida), que las consultas siguientes <b>reutilizan</b> el
 * mismo mapa y que la inicialización está protegida frente a varios hilos.</p>
 */
public final class DemostracionDiferida {

    /** Hilos que abren el mapa a la vez en la parte de concurrencia. */
    public static final int HILOS = 8;

    /** Clase de demostración: no se instancia. */
    private DemostracionDiferida() {
    }

    /** Ejecuta la demostración completa. */
    public static void ejecutar() {
        Consola.titulo("Patrón Lazy Initialization  -  El mapa del reino");

        // El generador cuenta cuántas veces se genera el mapa y avisa en la consola.
        AtomicInteger mapasGenerados = new AtomicInteger();
        Supplier<MapaDelReino> generador = () -> {
            MapaDelReino mapa = MapaDelReino.generar();
            mapasGenerados.incrementAndGet();
            Consola.info(">>> INICIALIZACIÓN: se genera el mapa ("
                    + mapa.obtenerCasillasCartografiadas() + " casillas cartografiadas) <<<");
            return mapa;
        };

        Consola.subtitulo("Antes del primer uso (el mapa no existe)");
        Partida partida = new Partida("Kael", generador);
        Consola.paso(1, "Empieza la partida de Kael        -> ¿mapa generado? " + siNo(partida.mapaYaGenerado())
                + " | mapas generados: " + mapasGenerados.get());
        Consola.paso(2, partida.explorar());
        Consola.paso(3, partida.explorar() + " -> ¿mapa generado? " + siNo(partida.mapaYaGenerado()));

        Consola.subtitulo("Primer uso (aquí ocurre la inicialización)");
        Consola.paso(4, "Kael consulta «capital» por primera vez");
        String capital = partida.consultarMapa("capital");
        Consola.info(capital);
        Consola.info("¿mapa generado? " + siNo(partida.mapaYaGenerado()) + " | mapas generados: " + mapasGenerados.get());
        MapaDelReino primerMapa = partida.obtenerMapa();

        Consola.subtitulo("Usos posteriores (se reutiliza el mismo mapa)");
        Consola.paso(5, "Kael consulta «volcan»  -> " + partida.consultarMapa("volcan"));
        Consola.paso(6, "Kael consulta «castillo» -> " + partida.consultarMapa("castillo"));
        Consola.info("¿Es el mismo objeto MapaDelReino? " + siNo(partida.obtenerMapa() == primerMapa)
                + " | mapas generados: " + mapasGenerados.get());

        demostrarConcurrencia();
    }

    /**
     * Varios hilos abren a la vez el mapa de una partida nueva: gracias al
     * bloqueo de doble verificación de {@link Diferido}, se genera una sola vez.
     */
    private static void demostrarConcurrencia() {
        Consola.subtitulo("Concurrencia: " + HILOS + " hilos abren el mapa a la vez");

        AtomicInteger mapasGenerados = new AtomicInteger();
        Partida partida = new Partida("Lyra", () -> {
            mapasGenerados.incrementAndGet();
            return MapaDelReino.generar();
        });
        Set<MapaDelReino> mapasVistos = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));
        CountDownLatch salida = new CountDownLatch(1);
        Thread[] hilos = new Thread[HILOS];
        for (int i = 0; i < HILOS; i++) {
            hilos[i] = new Thread(() -> {
                try {
                    salida.await(); // todos esperan la señal para empezar juntos
                    mapasVistos.add(partida.obtenerMapa());
                } catch (InterruptedException interrupcion) {
                    Thread.currentThread().interrupt();
                }
            });
            hilos[i].start();
        }
        Consola.paso(7, "Antes de la señal -> ¿mapa generado? " + siNo(partida.mapaYaGenerado()));
        salida.countDown();
        for (Thread hilo : hilos) {
            try {
                hilo.join();
            } catch (InterruptedException interrupcion) {
                Thread.currentThread().interrupt();
            }
        }
        Consola.paso(8, HILOS + " hilos pidieron el mapa -> mapas generados: " + mapasGenerados.get()
                + " | instancias distintas recibidas: " + mapasVistos.size());
        Consola.info("La inicialización está protegida (volatile + synchronized): no hay instancias duplicadas.");
    }

    /**
     * Convierte un valor lógico en texto para la consola.
     *
     * @param valor condición comprobada
     * @return "SÍ" o "NO"
     */
    private static String siNo(boolean valor) {
        return valor ? "SÍ" : "NO";
    }
}
