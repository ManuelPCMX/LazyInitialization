package rpg;

import rpg.patrones.diferida.DemostracionDiferida;

/**
 * Punto de entrada del proyecto <b>"Reino de Patrones - Lazy Initialization"</b>.
 *
 * <p>Ejecuta paso a paso el caso de uso del patrón <b>Lazy Initialization</b>:
 * <i>El mapa del reino</i>.</p>
 *
 * <p>Uso: {@code java rpg.Principal}</p>
 */
public final class Principal {

    /** Clase de arranque: no se instancia. */
    private Principal() {
    }

    /**
     * Método principal: ejecuta la demostración del patrón.
     *
     * @param argumentos no se usan
     */
    public static void main(String[] argumentos) {
        DemostracionDiferida.ejecutar();

        System.out.println();
        System.out.println("Fin de la aventura. ¡Gracias por jugar en el Reino de Patrones!");
    }
}
