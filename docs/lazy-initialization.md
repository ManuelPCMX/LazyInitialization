# 🗺️ Lazy Initialization — El mapa del reino

> **Definición:** La **inicialización diferida** retrasa la creación de un recurso costoso **hasta el primer momento en que realmente se necesita**. A partir de entonces se guarda y se **reutiliza la misma instancia**. Si nadie lo usa, nunca se crea.

![Infografía Lazy Initialization](infografia_patron.png)

## 1. Caso de uso en el RPG
| | |
|---|---|
| **Problema** | El mapa del reino tiene 200 × 200 casillas y cartografiarlo lleva tiempo y memoria. Si la partida lo generara siempre al empezar, todos los jugadores pagarían ese costo aunque muchos nunca abran el mapa, y el juego tardaría más en arrancar. |
| **Solución** | La partida no guarda un `MapaDelReino`, sino un `Diferido<MapaDelReino>`: una caja que sabe **cómo** crear el mapa pero no lo crea hasta que alguien llama a `obtener()`. La primera llamada lo genera y lo guarda; las demás devuelven el mismo objeto. |

## 2. Estructura UML
### Diagrama de clases
![Diagrama de clases Lazy Initialization](uml/diagrama-clases.svg)

### Diagrama de secuencia
![Diagrama de secuencia Lazy Initialization](uml/diagrama-secuencia.svg)

## 3. Participantes
| Clase | Rol | Archivo |
|---|---|---|
| `Diferido<T>` (`obtener()` crea en el primer uso y después reutiliza) | **Contenedor diferido** | [Diferido.java](../codigo-fuente/src/rpg/patrones/diferida/Diferido.java) |
| `MapaDelReino` (`generar()` cartografía 40 000 casillas) | **Recurso costoso** | [MapaDelReino.java](../codigo-fuente/src/rpg/patrones/diferida/MapaDelReino.java) |
| `Partida` (tiene un `Diferido<MapaDelReino>`) | **Dueño del recurso** | [Partida.java](../codigo-fuente/src/rpg/patrones/diferida/Partida.java) |
| `DemostracionDiferida` | Cliente | [DemostracionDiferida.java](../codigo-fuente/src/rpg/patrones/diferida/DemostracionDiferida.java) |

## 4. Código clave
```java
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
```

**¿Por qué dos verificaciones?** La primera evita el costo del bloqueo cuando el recurso ya existe (el caso normal). La segunda, ya dentro del `synchronized`, evita que dos hilos que llegaron a la vez creen dos mapas. `volatile` asegura que ningún hilo vea un objeto a medio construir.

## 5. Salida de la demostración (resumen)
```text
Antes del primer uso (el mapa no existe)
 [1] Empieza la partida de Kael        -> ¿mapa generado? NO | mapas generados: 0
 [3] Kael explora el camino (tramo 2) sin abrir el mapa -> ¿mapa generado? NO
Primer uso (aquí ocurre la inicialización)
 [4] Kael consulta «capital» por primera vez
 * >>> INICIALIZACIÓN: se genera el mapa (40000 casillas cartografiadas) <<<
Usos posteriores (se reutiliza el mismo mapa)
 * ¿Es el mismo objeto MapaDelReino? SÍ | mapas generados: 1
Concurrencia: 8 hilos abren el mapa a la vez
 [8] 8 hilos pidieron el mapa -> mapas generados: 1 | instancias distintas recibidas: 1
```

## 6. Pruebas ([PruebasDiferida.java](../pruebas/src/rpg/pruebas/PruebasDiferida.java))
- ✅ Crear el contenedor (o la partida) **no crea** el recurso.
- ✅ El **primer** `obtener()` lo crea; los siguientes **reutilizan la misma instancia**.
- ✅ Explorar no genera el mapa; la primera consulta sí, y solo una vez.
- ✅ **50 hilos** piden el mapa a la vez: se genera una sola vez.
- ✅ Si la creación falla, no queda inicializado y se reintenta.
- ✅ Se validan la fábrica, el nombre del héroe y el lugar consultado.

## 7. Ventajas y limitaciones
| 👍 Ventajas | 👎 Limitaciones |
|---|---|
| El programa arranca más rápido: no paga lo que todavía no usa | El primer uso es más lento (la «pausa» se traslada a ese momento) |
| Ahorra memoria y tiempo si el recurso nunca llega a usarse | Con varios hilos hay que proteger la inicialización |
| El costo se paga una sola vez; después se reutiliza | Un error de creación aparece tarde, en el primer uso |
| El contenedor `Diferido<T>` sirve para cualquier recurso | Añade una indirección y hace el código algo menos directo |

## 8. Relación con otros patrones y principios
- **Singleton:** su variante «perezosa» crea la instancia única en la primera llamada a `obtenerInstancia()`; aquí cada partida tiene su propio recurso.
- **Proxy virtual:** aplica la misma idea detrás de la interfaz del objeto real.
- **Multiton y Object Pool:** suelen crear sus instancias bajo demanda, es decir, con inicialización diferida.
- **Static Factory Method:** `MapaDelReino.generar()` es el método que el contenedor invoca cuando llega el momento.
- En Java existen alternativas estándar: el modismo *holder* de inicialización de clases y `Supplier` memorizados.
