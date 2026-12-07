# 📐 Diagramas UML · Patrón Lazy Initialization

Diagramas necesarios para entender el caso de uso **El mapa del reino**. Están en
formato **SVG** (vectorial). Se entregan **únicamente en SVG** dentro de `docs/uml/`.

| Archivo | Qué muestra |
|---|---|
| [diagrama-clases.svg](uml/diagrama-clases.svg) | Clases, su **rol en el patrón** (contenedor diferido, recurso costoso, dueño del recurso, cliente), atributos, métodos y relaciones |
| [diagrama-secuencia.svg](uml/diagrama-secuencia.svg) | El **flujo** del caso de uso: explorar sin mapa, primera consulta (se crea el recurso) y segunda consulta (se reutiliza) |

## Notación usada
| Símbolo | Significado |
|---|---|
| `«interface»`, `«cliente»`… | Estereotipo: tipo de elemento o rol en el patrón |
| `+` / `−` / `~` | Público / privado / visible solo en el paquete |
| Texto subrayado | Miembro `static` |
| Línea punteada con triángulo hueco ┄▷ | Realización (`implements`) |
| Línea continua con flecha abierta ──> | Asociación (una clase guarda a la otra en un campo) |
| Línea punteada con flecha abierta ┄> | Dependencia («usa», «create») |
| Flecha con punta rellena → (secuencia) | Llamada a un método |
| Flecha punteada ┄> (secuencia) | Retorno, creación («create») o excepción (en rojo) |
| Nota en cursiva | Aclaración sobre el estado del recurso en ese momento |
| Círculos numerados | Orden de los pasos del flujo |

## Diagrama de clases
![Diagrama de clases](uml/diagrama-clases.svg)

## Diagrama de secuencia
![Diagrama de secuencia](uml/diagrama-secuencia.svg)
