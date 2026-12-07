# 🗺️ Patrón Lazy Initialization · Reino de Patrones

### Inicialización diferida — El mapa del reino

> Proyecto de **Ingeniería de Software** que implementa en Java el patrón
> **Lazy Initialization** (inicialización diferida) mediante un caso de uso de
> **«Reino de Patrones»**, un videojuego de rol (RPG) original. Generar el mapa
> del reino (40 000 casillas) es costoso, así que la partida **no lo crea al
> empezar**: se genera **la primera vez** que el héroe lo consulta y después se
> **reutiliza la misma instancia**. La inicialización está **protegida** frente a
> varios hilos.
> El proyecto incluye un **flujo agéntico** de 5 agentes de IA y la validación
> humana del equipo.

☕ Java 17+ (probado con OpenJDK 26) · 🧪 11 pruebas, 0 fallidas · 📐 2 diagramas UML (SVG) · 🖼️ 1 infografía · 🤖 5 agentes · 🇪🇸 100 % en español

![Infografía del patrón Lazy Initialization](docs/infografia_patron.png)

---

## 📑 Contenido
1. [Problema y caso de uso](#-problema-y-caso-de-uso)
2. [Patrón aplicado](#-patrón-aplicado)
3. [Cuándo ocurre la inicialización y cómo se protege](#-cuándo-ocurre-la-inicialización-y-cómo-se-protege)
4. [Estructura de carpetas](#-estructura-de-carpetas)
5. [Requisitos](#-requisitos)
6. [Instrucciones para ejecutar](#-instrucciones-para-ejecutar)
7. [Diagramas UML](#-diagramas-uml)
8. [Pruebas](#-pruebas)
9. [Flujo agéntico](#-flujo-agéntico)
10. [Documentación](#-documentación)
11. [Cumplimiento de la tarea](#-cumplimiento-de-la-tarea)
12. [Tecnologías y referencias](#-tecnologías-y-referencias)

---

## 🎮 Problema y caso de uso

| | |
|---|---|
| **Problema** | El mapa del reino tiene 200 × 200 casillas y cartografiarlo lleva tiempo y memoria. Si la partida lo generara siempre al empezar, todos los jugadores pagarían ese costo aunque muchos nunca abran el mapa, y el juego tardaría más en arrancar. |
| **Caso de uso** | **Generar el mapa del reino solo cuando el héroe lo consulta.** Kael empieza una partida y explora sin abrir el mapa (no se genera nada). En su primera consulta el mapa se genera, y en las consultas siguientes se reutiliza el mismo objeto. |
| **Actor** | El jugador, representado por la clase cliente `DemostracionDiferida`, que juega una `Partida`. |
| **Variantes** | **Antes del primer uso** (el mapa no existe), **primer uso** (se inicializa), **usos posteriores** (se reutiliza), **acceso concurrente** (8 hilos, un solo mapa) y **fallo de creación** (no queda inicializado y se reintenta en el siguiente uso). |

---

## 💡 Patrón aplicado

> La **inicialización diferida** retrasa la creación de un recurso costoso **hasta el primer momento en que realmente se necesita**. A partir de entonces se guarda y se **reutiliza la misma instancia**. Si nadie lo usa, nunca se crea.

| Rol del patrón | Clase | Archivo |
|---|---|---|
| **Contenedor diferido** | `Diferido<T>` (`obtener()` crea en el primer uso y después reutiliza) | [Diferido.java](codigo-fuente/src/rpg/patrones/diferida/Diferido.java) |
| **Recurso costoso** | `MapaDelReino` (`generar()` cartografía 40 000 casillas) | [MapaDelReino.java](codigo-fuente/src/rpg/patrones/diferida/MapaDelReino.java) |
| **Dueño del recurso** | `Partida` (tiene un `Diferido<MapaDelReino>`) | [Partida.java](codigo-fuente/src/rpg/patrones/diferida/Partida.java) |
| Cliente | `DemostracionDiferida` | [DemostracionDiferida.java](codigo-fuente/src/rpg/patrones/diferida/DemostracionDiferida.java) |

**El contenedor diferido (genérico y seguro con hilos):**
```java
public final class Diferido<T> {
    private final Supplier<? extends T> fabrica;
    private volatile T valor;                       // null = todavía no se ha creado

    public T obtener() {
        T actual = valor;                           // 1.ª verificación (rápida, sin bloqueo)
        if (actual == null) {
            synchronized (this) {
                actual = valor;                     // 2.ª verificación (segura, con bloqueo)
                if (actual == null) {
                    actual = fabrica.get();         // aquí ocurre la inicialización
                    if (actual == null) {
                        throw new IllegalStateException("La fábrica no creó el recurso (devolvió null).");
                    }
                    valor = actual;
                }
            }
        }
        return actual;                              // después: siempre la misma instancia
    }
}
```

**La partida guarda el mapa «en diferido»:**
```java
public final class Partida {
    private final Diferido<MapaDelReino> mapa;      // se declara, pero NO se genera

    public Partida(String heroe) {
        this(heroe, MapaDelReino::generar);         // solo se guarda «cómo» generarlo
    }

    public String consultarMapa(String lugar) {
        MapaDelReino mapaDelReino = mapa.obtener(); // aquí puede ocurrir la inicialización
        return mapaDelReino.buscar(lugar).orElse(…);
    }
}
```

---

## ⚡ Cuándo ocurre la inicialización y cómo se protege

### ¿Cuándo se crea el mapa?

| Momento | ¿Existe el mapa? | Evidencia en la ejecución |
|---|---|---|
| `new Partida("Kael")` | **No** | `¿mapa generado? NO \| mapas generados: 0` |
| `explorar()` (las veces que sea) | **No** | `¿mapa generado? NO` |
| **Primera** llamada a `consultarMapa(…)` | **Se genera aquí** | `>>> INICIALIZACIÓN: se genera el mapa (40000 casillas cartografiadas) <<<` |
| Llamadas siguientes | **Sí, el mismo** | `¿Es el mismo objeto MapaDelReino? SÍ \| mapas generados: 1` |

Si el héroe nunca consulta el mapa, **nunca se genera**: ese es el ahorro.

### Concurrencia: la inicialización está protegida

En este caso **sí aplica la concurrencia** (un juego puede pedir el mapa desde
el hilo de dibujo y desde el de lógica a la vez), así que `Diferido<T>` protege
la inicialización con **doble verificación**:

| Elemento | Para qué sirve |
|---|---|
| `volatile T valor` | Garantiza que todos los hilos ven el valor ya publicado y completo |
| 1.ª verificación sin bloqueo | Una vez creado, `obtener()` es rápido: no entra al `synchronized` |
| `synchronized (this)` | Solo un hilo a la vez puede crear el recurso |
| 2.ª verificación con bloqueo | El hilo que esperaba descubre que otro ya lo creó y **no crea un duplicado** |

La demostración lanza **8 hilos** a la vez (y las pruebas, **50**): el mapa se
genera **una sola vez** y todos reciben **la misma instancia**.

### Otros comportamientos definidos

| Situación | Comportamiento |
|---|---|
| La creación lanza una excepción | El contenedor **no queda inicializado**; el siguiente `obtener()` lo vuelve a intentar |
| La fábrica devuelve `null` | `IllegalStateException` («La fábrica no creó el recurso») |
| Fábrica nula al construir | `NullPointerException` con mensaje en español |
| Cada `Partida` | Tiene **su propio** mapa diferido (no es un Singleton) |

---

## 📁 Estructura de carpetas

```text
📦 LazyInitialization/
│
├── 📘 README.md                          ← este documento
├── 📏 CLAUDE.md                          ← reglas comunes para los agentes de IA
├── 🙈 .gitignore / .gitattributes
│
├── 🤖 .claude/                           ← implementación del flujo agéntico
│   ├── agents/                           ← los 5 agentes especializados
│   │   ├── analista-de-patrones.md
│   │   ├── desarrollador-java.md
│   │   ├── probador-java.md
│   │   ├── documentador-tecnico.md
│   │   └── revisor-de-calidad.md
│   └── commands/
│       └── construir-caso-de-uso.md      ← orquestador: /construir-caso-de-uso
│
├── ☕ codigo-fuente/                      ← CÓDIGO JAVA
│   └── src/rpg/
│       ├── Principal.java                ← punto de entrada (main)
│       ├── utilidades/
│       │   └── Consola.java              ← formato de la salida por consola
│       └── patrones/diferida/           ← CLASES DEL PATRÓN
│           ├── Diferido.java              ← «Contenedor diferido»: crea en el primer uso
│           ├── MapaDelReino.java          ← «Recurso costoso»
│           ├── Partida.java               ← «Dueño del recurso»
│           ├── DemostracionDiferida.java  ← «Cliente»: ejecuta el caso de uso
│
├── 🧪 pruebas/                           ← PRUEBAS AUTOMÁTICAS
│   └── src/rpg/pruebas/
│       ├── Verificador.java               ← mini marco de pruebas (sin dependencias)
│       ├── PruebasDiferida.java           ← pruebas del patrón
│       └── EjecutorDePruebas.java         ← ejecuta las pruebas
│
├── 📚 docs/                              ← DOCUMENTACIÓN Y ENTREGABLES
│   ├── flujo_agentico.md                 ← flujo de trabajo asistido (entregable 4)
│   ├── infografia_patron.png             ← infografía del patrón (entregable 6)
│   ├── uml/                              ← diagramas UML, solo SVG (entregable 5)
│   │   ├── diagrama-clases.svg
│   │   └── diagrama-secuencia.svg
│   ├── README.md                         ← índice de la documentación
│   ├── lazy-initialization.md            ← el patrón explicado a fondo
│   ├── diagramas-uml.md                  ← notación de los diagramas
│   ├── guia-de-ejecucion.md              ← requisitos y solución de problemas
│   ├── pruebas.md                        ← estrategia y resultados
│   ├── fuentes/
│   │   └── infografia_patron.svg         ← fuente editable de la infografía
│   └── flujo_agentico/                   ← material de apoyo del flujo agéntico
│       ├── bitacora.md                   ← registro de ejecuciones y correcciones
│       ├── diagrama-flujo-agentico.svg / .png
│       ├── especificaciones/lazy-initialization.md
│       └── plantillas/especificacion-caso-de-uso.md
│
└── ⚙️ scripts/                            ← AUTOMATIZACIÓN
    ├── compilar.ps1 / compilar.sh
    ├── ejecutar.ps1 / ejecutar.sh
    ├── probar.ps1   / probar.sh
    └── generar-imagenes.ps1              ← exporta la infografía SVG a PNG
```

> La carpeta `bin/` se crea al compilar y no se sube al repositorio.

---

## 🧰 Requisitos

- **JDK 17 o superior** (probado con OpenJDK 26). `java -version` y `javac -version` deben funcionar.
- No se necesita Maven, Gradle, ninguna librería externa ni conexión a internet.
- Opcional: PowerShell (Windows) o Bash (Linux, macOS o Git Bash) para los scripts.

---

## 🚀 Instrucciones para ejecutar

Desde la carpeta raíz del proyecto:

**Windows (PowerShell)**
```powershell
.\scripts\ejecutar.ps1     # compila y ejecuta el caso de uso
.\scripts\probar.ps1       # compila y ejecuta las pruebas
```

**Linux / macOS / Git Bash**
```bash
./scripts/ejecutar.sh
./scripts/probar.sh
```

**Manual (sin scripts)**
```bash
javac -encoding UTF-8 -d bin/app $(find codigo-fuente/src -name "*.java")
java -Dstdout.encoding=UTF-8 -cp bin/app rpg.Principal
```

Si PowerShell bloquea los scripts: `powershell -ExecutionPolicy Bypass -File .\scripts\ejecutar.ps1`.
Más detalles en la [guía de ejecución](docs/guia-de-ejecucion.md).

### Salida del programa

La demostración muestra **cuándo** ocurre la inicialización (en la primera consulta, no antes),
la **reutilización** de la misma instancia y el acceso desde **8 hilos**.

```text
======================================================================
  PATRÓN LAZY INITIALIZATION  -  EL MAPA DEL REINO
======================================================================

  Antes del primer uso (el mapa no existe)
----------------------------------------------------------------------
   [1] Empieza la partida de Kael        -> ¿mapa generado? NO | mapas generados: 0
   [2] Kael explora el camino (tramo 1) sin abrir el mapa
   [3] Kael explora el camino (tramo 2) sin abrir el mapa -> ¿mapa generado? NO

  Primer uso (aquí ocurre la inicialización)
----------------------------------------------------------------------
   [4] Kael consulta «capital» por primera vez
   * >>> INICIALIZACIÓN: se genera el mapa (40000 casillas cartografiadas) <<<
   * Capital del Reino: casilla (100, 100), en el centro del mapa
   * ¿mapa generado? SÍ | mapas generados: 1

  Usos posteriores (se reutiliza el mismo mapa)
----------------------------------------------------------------------
   [5] Kael consulta «volcan»  -> Volcán Ardiente: casilla (180, 40), en el extremo noreste
   [6] Kael consulta «castillo» -> «castillo» no aparece en el mapa. Lugares conocidos: aldea, bosque, capital, volcan
   * ¿Es el mismo objeto MapaDelReino? SÍ | mapas generados: 1

  Concurrencia: 8 hilos abren el mapa a la vez
----------------------------------------------------------------------
   [7] Antes de la señal -> ¿mapa generado? NO
   [8] 8 hilos pidieron el mapa -> mapas generados: 1 | instancias distintas recibidas: 1
   * La inicialización está protegida (volatile + synchronized): no hay instancias duplicadas.

Fin de la aventura. ¡Gracias por jugar en el Reino de Patrones!
```

---

## 📐 Diagramas UML

Se entregan **únicamente en formato SVG** dentro de [`docs/uml/`](docs/uml/).

| Diagrama de clases (roles del patrón) | Diagrama de secuencia (caso de uso) |
|:-:|:-:|
| [<img src="docs/uml/diagrama-clases.svg" width="420">](docs/uml/diagrama-clases.svg) | [<img src="docs/uml/diagrama-secuencia.svg" width="420">](docs/uml/diagrama-secuencia.svg) |

Notación explicada en [docs/diagramas-uml.md](docs/diagramas-uml.md).

---

## 🧪 Pruebas

**11 pruebas superadas · 0 fallidas** · compilación con `javac -Xlint:all` sin avisos.

- ✅ Crear el contenedor (o la partida) **no crea** el recurso.
- ✅ El **primer** `obtener()` lo crea; los siguientes **reutilizan la misma instancia**.
- ✅ Explorar no genera el mapa; la primera consulta sí, y solo una vez.
- ✅ **50 hilos** piden el mapa a la vez: se genera una sola vez.
- ✅ Si la creación falla, no queda inicializado y se reintenta.
- ✅ Se validan la fábrica, el nombre del héroe y el lugar consultado.

Detalle y resultado completo en [docs/pruebas.md](docs/pruebas.md).

---

## 🤖 Flujo agéntico

El proyecto incluye un **flujo agéntico para Claude Code**: un orquestador
(`/construir-caso-de-uso`) coordina a **5 agentes especializados** (analista,
desarrollador, probador, documentador y revisor), y el **equipo valida** cada
resultado antes de entregarlo.

![Flujo agéntico](docs/flujo_agentico/diagrama-flujo-agentico.png)

Objetivo, entradas, pasos, agentes y herramientas, archivos generados y
validación humana: **[docs/flujo_agentico.md](docs/flujo_agentico.md)**.

---

## 📚 Documentación

| Documento | Contenido |
|---|---|
| [docs/flujo_agentico.md](docs/flujo_agentico.md) | Flujo de trabajo asistido por IA y validación humana |
| [docs/uml/](docs/uml/) | Diagrama de clases y diagrama de secuencia (SVG) |
| [docs/infografia_patron.png](docs/infografia_patron.png) | Infografía: definición, funcionamiento, cuándo usarlo, ventajas y limitaciones |
| [docs/lazy-initialization.md](docs/lazy-initialization.md) | Definición, caso de uso, participantes, código, ventajas y limitaciones |
| [docs/guia-de-ejecucion.md](docs/guia-de-ejecucion.md) | Requisitos, ejecución y solución de problemas |
| [docs/pruebas.md](docs/pruebas.md) | Estrategia de pruebas y resultados |
| [CLAUDE.md](CLAUDE.md) | Reglas comunes que respetan todos los agentes |

---

## ✅ Cumplimiento de la tarea

**Criterios de aceptación del patrón Lazy Initialization**

| Criterio | Dónde se cumple |
|---|---|
| Evita crear el recurso antes de su primer uso y reutiliza la misma instancia después de inicializarlo | `Diferido<T>.obtener()` crea el valor en la primera llamada y después devuelve siempre el mismo ([Diferido.java](codigo-fuente/src/rpg/patrones/diferida/Diferido.java)) |
| Demuestra en ejecución cuándo ocurre la inicialización y que posteriormente se reutiliza | [Salida del programa](#salida-del-programa): pasos 1–3 (no existe), 4 (se inicializa) y 5–6 (mismo objeto, «mapas generados: 1») |
| Si aplica concurrencia, protege la inicialización o justifica la suposición de uso secuencial | Aplica: `volatile` + `synchronized` con doble verificación; paso 8 de la demostración (8 hilos) y prueba con 50 hilos. Ver [Cuándo ocurre la inicialización y cómo se protege](#-cuándo-ocurre-la-inicialización-y-cómo-se-protege) |

**Entregables obligatorios**

| # | Entregable | Dónde |
|:-:|---|---|
| 1 | URL del repositorio Git | <https://github.com/ManuelPCMX/LazyInitialization> |
| 2 | Código Java ejecutable, organizado en carpetas y en español | [`codigo-fuente/`](codigo-fuente/), [`pruebas/`](pruebas/), [`scripts/`](scripts/) |
| 3 | README con problema, caso de uso, patrón, estructura, requisitos y ejecución | Este archivo |
| 4 | `docs/flujo_agentico.md` | [docs/flujo_agentico.md](docs/flujo_agentico.md) |
| 5 | UML de clases y de secuencia, solo SVG, en `docs/uml/` | [docs/uml/](docs/uml/) |
| 6 | `docs/infografia_patron.png` | [docs/infografia_patron.png](docs/infografia_patron.png) |

---

## 🔧 Tecnologías y referencias

**Tecnologías:** Java 17+ (OpenJDK 26) · PowerShell / Bash · SVG · Git · Claude Code (agentes y comandos).

**Referencias**
- Fowler, M. (2002). *Patterns of Enterprise Application Architecture* («Lazy Load»). Addison-Wesley.
- Bloch, J. (2018). *Effective Java* (3.ª ed.), ítem 83: «Use lazy initialization judiciously». Addison-Wesley.
- Goetz, B. et al. (2006). *Java Concurrency in Practice*, sección 16.2 (publicación segura y doble verificación). Addison-Wesley.
- Gamma, E., Helm, R., Johnson, R. y Vlissides, J. (1994). *Design Patterns: Elements of Reusable Object-Oriented Software*. Addison-Wesley.

---

<p align="center">⚔️ Reino de Patrones · Patrón Lazy Initialization · Ingeniería de Software</p>
