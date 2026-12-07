# Especificación de caso de uso · Lazy Initialization

## 1. Datos generales
| Campo | Valor |
|---|---|
| Patrón | Lazy Initialization (Inicialización diferida) |
| Temática | Videojuego de rol (RPG) «Reino de Patrones» |
| Caso de uso | Generar el mapa del reino solo cuando el héroe lo consulta |
| Paquete Java | `rpg.patrones.diferida` |

## 2. Problema
Generar el mapa del reino (40 000 casillas) es costoso. Si se generara siempre al empezar la
partida, se pagaría ese costo aunque el jugador nunca abra el mapa.

## 3. Solución con el patrón
`Partida` guarda un `Diferido<MapaDelReino>`. El mapa se genera en la primera llamada a
`obtener()` y después se reutiliza. La inicialización se protege con `volatile` y `synchronized`.

## 4. Clases y roles
| Clase | Tipo | Rol en el patrón | Responsabilidad |
|---|---|---|---|
| `Diferido<T>` | clase genérica | **Contenedor diferido** | Crear el recurso en el primer uso y reutilizarlo |
| `MapaDelReino` | clase | **Recurso costoso** | Cartografiar el reino y localizar lugares |
| `Partida` | clase | **Dueño del recurso** | Explorar y consultar el mapa |
| `DemostracionDiferida` | clase | Cliente | Ejecutar el caso de uso |

## 5. Flujo del caso de uso
1. Empieza la partida de Kael: el mapa no existe.
2. Kael explora dos tramos sin abrir el mapa: sigue sin existir.
3. Kael consulta «capital»: en ese momento se genera el mapa.
4. Kael consulta «volcan» y «castillo»: se reutiliza el mismo mapa.
5. Ocho hilos abren el mapa de otra partida a la vez: se genera una sola vez.

## 6. Casos de prueba
| # | Descripción | Resultado esperado |
|---|---|---|
| 1 | Crear el contenedor | 0 creaciones |
| 2 | Primer `obtener()` | 1 creación |
| 3 | Varios `obtener()` | Misma instancia, 1 creación |
| 4 | Empezar y explorar | El mapa no se genera |
| 5 | Varias consultas | 1 sola generación |
| 6 | Dos partidas | Dos mapas distintos |
| 7 | 50 hilos a la vez | 1 generación, 1 instancia |
| 8 | La creación falla | No inicializado; se reintenta |
| 9 | Fábrica nula o que devuelve `null` | Excepción |
| 10 | Mapa generado | 40 000 casillas, 4 lugares |
| 11 | Héroe o lugar vacíos | `IllegalArgumentException` |

## 7. Criterios de aceptación
- [x] Compila sin avisos.
- [x] Todas las pruebas pasan.
- [x] Todo el código está comentado y en español.
- [x] El recurso no se crea antes de su primer uso.
- [x] Después de inicializarlo se reutiliza la misma instancia.
- [x] La inicialización está protegida frente a varios hilos.
