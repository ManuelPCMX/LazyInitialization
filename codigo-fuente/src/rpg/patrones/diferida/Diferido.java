package rpg.patrones.diferida;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * LAZY INITIALIZATION — <b>Inicializador diferido</b> (contenedor perezoso).
 *
 * <p>Guarda la <b>receta</b> para crear un recurso costoso (un
 * {@link Supplier}) en lugar del recurso. El recurso se crea la <b>primera
 * vez</b> que alguien llama a {@link #obtener()} y esa misma instancia se
 * reutiliza en todas las llamadas posteriores.</p>
 *
 * <p><b>Concurrencia:</b> en un juego varios hilos (interfaz, guardado
 * automático, red) pueden pedir el recurso a la vez, así que la
 * inicialización está protegida con <b>bloqueo de doble verificación</b>:
 * el campo es {@code volatile} y la creación ocurre dentro de un bloque
 * {@code synchronized}. Aunque muchos hilos lleguen juntos, la fábrica se
 * ejecuta <b>una sola vez</b>.</p>
 *
 * <p><b>Si la creación falla:</b> la excepción se propaga a quien llamó, el
 * contenedor sigue sin inicializar y la siguiente llamada lo intenta de nuevo.</p>
 *
 * @param <T> tipo del recurso costoso
 */
public final class Diferido<T> {

    /** Receta para crear el recurso; se ejecuta como máximo una vez con éxito. */
    private final Supplier<? extends T> fabrica;

    /** El recurso; {@code null} mientras nadie lo haya pedido. */
    private volatile T valor;

    /**
     * Crea el contenedor. <b>No crea el recurso.</b>
     *
     * @param fabrica código que sabe crear el recurso
     * @throws NullPointerException si no se indica la fábrica
     */
    public Diferido(Supplier<? extends T> fabrica) {
        this.fabrica = Objects.requireNonNull(fabrica, "Se necesita una fábrica para crear el recurso.");
    }

    /**
     * Devuelve el recurso. Lo crea si es la primera vez que se pide.
     *
     * @return el recurso (siempre la misma instancia)
     * @throws IllegalStateException si la fábrica devuelve {@code null}
     */
    public T obtener() {
        T actual = valor;                       // 1.ª verificación (rápida, sin bloqueo)
        if (actual == null) {
            synchronized (this) {
                actual = valor;                 // 2.ª verificación (segura, con bloqueo)
                if (actual == null) {
                    actual = fabrica.get();     // aquí ocurre la inicialización
                    if (actual == null) {
                        throw new IllegalStateException("La fábrica no creó el recurso (devolvió null).");
                    }
                    valor = actual;
                }
            }
        }
        return actual;
    }

    /** @return {@code true} si el recurso ya fue creado */
    public boolean estaInicializado() {
        return valor != null;
    }
}
