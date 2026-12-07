# 🧪 Pruebas · Patrón Lazy Initialization

## Estrategia
- **Pruebas unitarias automáticas** escritas en Java puro.
- Se usa un **mini marco de pruebas propio** ([Verificador.java](../pruebas/src/rpg/pruebas/Verificador.java))
  para no depender de JUnit ni de descargas: el proyecto se prueba solo con el JDK.
- Usan una **fábrica con contador** (`Supplier` que cuenta sus llamadas) para comprobar exactamente
  cuántas veces se crea el recurso: 0 antes del primer uso y 1 después.
- Incluyen una **prueba de concurrencia** con 50 hilos que arrancan a la vez mediante un `CountDownLatch`.
- [EjecutorDePruebas.java](../pruebas/src/rpg/pruebas/EjecutorDePruebas.java) termina con
  código de salida `0` si todo pasa y `1` si algo falla (útil para integración continua).

## Cómo ejecutarlas
```powershell
.\scripts\probar.ps1      # Windows
./scripts/probar.sh       # Linux / macOS / Git Bash
```

## Casos de prueba ([PruebasDiferida.java](../pruebas/src/rpg/pruebas/PruebasDiferida.java))
| # | Prueba | Qué demuestra |
|---|---|---|
| 1 | Crear el contenedor no crea el recurso | 0 creaciones; `estaInicializado()` es falso |
| 2 | El primer `obtener()` crea el recurso | 1 creación; `estaInicializado()` es verdadero |
| 3 | Los `obtener()` posteriores reutilizan la misma instancia | Mismo objeto (`==`) y 1 sola creación |
| 4 | Empezar la partida y explorar no generan el mapa | `mapaYaGenerado()` es falso |
| 5 | La primera consulta genera el mapa y las siguientes lo reutilizan | 1 sola generación tras varias consultas |
| 6 | Cada partida tiene su propio mapa diferido | Instancias distintas entre partidas |
| 7 | 50 hilos piden el mapa a la vez | 1 generación y 1 sola instancia recibida |
| 8 | Si la creación falla, se reintenta | No queda inicializado; el siguiente uso lo crea |
| 9 | Fábrica nula o que devuelve `null` | `NullPointerException` / `IllegalStateException` |
| 10 | El mapa generado es correcto | 40 000 casillas y sus 4 lugares |
| 11 | La partida valida sus datos | `IllegalArgumentException` (héroe o lugar vacíos) |

## Último resultado
Ejecutado el 06/12/2026 con OpenJDK 26 en Windows 11:
```text
PRUEBAS AUTOMÁTICAS - PATRÓN LAZY INITIALIZATION

== Lazy Initialization - Diferido y Partida ==
  [OK]    crear el contenedor no crea el recurso
  [OK]    el primer obtener() crea el recurso
  [OK]    los obtener() posteriores reutilizan la misma instancia
  [OK]    empezar la partida y explorar no generan el mapa
  [OK]    la primera consulta genera el mapa y las siguientes lo reutilizan
  [OK]    cada partida tiene su propio mapa diferido
  [OK]    50 hilos piden el mapa a la vez: se genera una sola vez
  [OK]    si la creación falla, no queda inicializado y se reintenta en el siguiente uso
  [OK]    se rechazan una fábrica nula y una fábrica que devuelve null
  [OK]    el mapa generado tiene 40 000 casillas y sus 4 lugares
  [OK]    la partida valida el nombre del héroe y el lugar consultado

------------------------------------------------------------
Pruebas superadas: 11
Pruebas fallidas:  0
RESULTADO: TODAS LAS PRUEBAS PASARON
------------------------------------------------------------
```
Además, el código compila con `javac -Xlint:all` **sin ningún aviso**.
