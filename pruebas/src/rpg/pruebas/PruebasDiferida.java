package rpg.pruebas;

import rpg.patrones.diferida.Diferido;
import rpg.patrones.diferida.MapaDelReino;
import rpg.patrones.diferida.Partida;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static rpg.pruebas.Verificador.esVerdadero;
import static rpg.pruebas.Verificador.lanzaExcepcion;
import static rpg.pruebas.Verificador.sonIguales;

/**
 * Pruebas del patrón <b>Lazy Initialization</b> ({@link Diferido} y {@link Partida}).
 */
public final class PruebasDiferida {

    private PruebasDiferida() {
    }

    /**
     * Ejecuta todas las pruebas del patrón.
     *
     * @param v verificador que acumula los resultados
     */
    public static void ejecutar(Verificador v) {
        v.grupo("Lazy Initialization - Diferido y Partida");

        v.prueba("crear el contenedor no crea el recurso", () -> {
            AtomicInteger creaciones = new AtomicInteger();
            Diferido<String> diferido = new Diferido<>(() -> "recurso " + creaciones.incrementAndGet());
            esVerdadero(!diferido.estaInicializado(), "no debería estar inicializado");
            sonIguales(0, creaciones.get());
        });

        v.prueba("el primer obtener() crea el recurso", () -> {
            AtomicInteger creaciones = new AtomicInteger();
            Diferido<String> diferido = new Diferido<>(() -> "recurso " + creaciones.incrementAndGet());
            sonIguales("recurso 1", diferido.obtener());
            esVerdadero(diferido.estaInicializado(), "debería estar inicializado");
            sonIguales(1, creaciones.get());
        });

        v.prueba("los obtener() posteriores reutilizan la misma instancia", () -> {
            AtomicInteger creaciones = new AtomicInteger();
            Diferido<Object> diferido = new Diferido<>(() -> {
                creaciones.incrementAndGet();
                return new Object();
            });
            Object primero = diferido.obtener();
            for (int i = 0; i < 50; i++) {
                esVerdadero(diferido.obtener() == primero, "debería devolver siempre el mismo objeto");
            }
            sonIguales(1, creaciones.get());
        });

        v.prueba("empezar la partida y explorar no generan el mapa", () -> {
            AtomicInteger mapas = new AtomicInteger();
            Partida partida = new Partida("Kael", () -> {
                mapas.incrementAndGet();
                return MapaDelReino.generar();
            });
            partida.explorar();
            partida.explorar();
            esVerdadero(!partida.mapaYaGenerado(), "el mapa no debería existir todavía");
            sonIguales(0, mapas.get());
            sonIguales(2, partida.obtenerPasosExplorados());
        });

        v.prueba("la primera consulta genera el mapa y las siguientes lo reutilizan", () -> {
            AtomicInteger mapas = new AtomicInteger();
            Partida partida = new Partida("Kael", () -> {
                mapas.incrementAndGet();
                return MapaDelReino.generar();
            });
            esVerdadero(partida.consultarMapa("capital").startsWith("Capital del Reino"), "debería encontrar la capital");
            sonIguales(1, mapas.get());
            MapaDelReino mapa = partida.obtenerMapa();
            partida.consultarMapa("volcan");
            partida.consultarMapa("aldea");
            esVerdadero(partida.obtenerMapa() == mapa, "debería ser el mismo mapa");
            sonIguales(1, mapas.get());
        });

        v.prueba("cada partida tiene su propio mapa diferido", () -> {
            Partida una = new Partida("Kael");
            Partida otra = new Partida("Lyra");
            una.consultarMapa("aldea");
            esVerdadero(una.mapaYaGenerado(), "la primera partida ya generó su mapa");
            esVerdadero(!otra.mapaYaGenerado(), "la segunda partida no debería tener mapa todavía");
        });

        v.prueba("50 hilos piden el mapa a la vez: se genera una sola vez", () -> {
            AtomicInteger mapas = new AtomicInteger();
            Partida partida = new Partida("Lyra", () -> {
                mapas.incrementAndGet();
                return MapaDelReino.generar();
            });
            Set<MapaDelReino> vistos = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));
            CountDownLatch salida = new CountDownLatch(1);
            Thread[] hilos = new Thread[50];
            for (int i = 0; i < hilos.length; i++) {
                hilos[i] = new Thread(() -> {
                    try {
                        salida.await();
                        vistos.add(partida.obtenerMapa());
                    } catch (InterruptedException interrupcion) {
                        Thread.currentThread().interrupt();
                    }
                });
                hilos[i].start();
            }
            salida.countDown();
            for (Thread hilo : hilos) {
                try {
                    hilo.join();
                } catch (InterruptedException interrupcion) {
                    Thread.currentThread().interrupt();
                }
            }
            sonIguales(1, mapas.get());
            sonIguales(1, vistos.size());
        });

        v.prueba("si la creación falla, no queda inicializado y se reintenta en el siguiente uso", () -> {
            AtomicInteger intentos = new AtomicInteger();
            Diferido<String> diferido = new Diferido<>(() -> {
                if (intentos.incrementAndGet() == 1) {
                    throw new IllegalStateException("el cartógrafo se quedó sin tinta");
                }
                return "mapa";
            });
            lanzaExcepcion(IllegalStateException.class, diferido::obtener);
            esVerdadero(!diferido.estaInicializado(), "no debería quedar inicializado tras el fallo");
            sonIguales("mapa", diferido.obtener());
            sonIguales(2, intentos.get());
        });

        v.prueba("se rechazan una fábrica nula y una fábrica que devuelve null", () -> {
            lanzaExcepcion(NullPointerException.class, () -> new Diferido<String>(null));
            Diferido<String> vacio = new Diferido<>(() -> null);
            lanzaExcepcion(IllegalStateException.class, vacio::obtener);
            esVerdadero(!vacio.estaInicializado(), "no debería quedar inicializado");
        });

        v.prueba("el mapa generado tiene 40 000 casillas y sus 4 lugares", () -> {
            MapaDelReino mapa = MapaDelReino.generar();
            sonIguales(MapaDelReino.LADO * MapaDelReino.LADO, mapa.obtenerCasillasCartografiadas());
            sonIguales(4, mapa.obtenerLugares().size());
            esVerdadero(mapa.buscar(" VOLCAN ").isPresent(), "debería encontrar el volcán sin importar mayúsculas");
            esVerdadero(mapa.buscar("castillo").isEmpty(), "el castillo no existe en el mapa");
        });

        v.prueba("la partida valida el nombre del héroe y el lugar consultado", () -> {
            lanzaExcepcion(IllegalArgumentException.class, () -> new Partida("  "));
            lanzaExcepcion(NullPointerException.class, () -> new Partida("Kael", null));
            Partida partida = new Partida("Kael");
            lanzaExcepcion(IllegalArgumentException.class, () -> partida.consultarMapa(" "));
            esVerdadero(!partida.mapaYaGenerado(), "una consulta inválida no debería generar el mapa");
            esVerdadero(partida.consultarMapa("castillo").contains("no aparece en el mapa"),
                    "un lugar desconocido debería avisarse sin error");
        });
    }
}
