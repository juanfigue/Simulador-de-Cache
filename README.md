# Simulador de Caché — OPAM / UTP

Simulador interactivo de memoria caché desarrollado en Java con interfaz gráfica Swing.  
Permite configurar y analizar el comportamiento de una caché bajo los tres tipos de mapeo clásicos y tres políticas de reemplazo, calculando estadísticas de HIT/MISS en tiempo real.

---

 Descripción del proyecto

La memoria caché es un componente fundamental en la arquitectura de computadores modernos. Este simulador permite visualizar paso a paso cómo se comporta la caché bajo diferentes configuraciones, haciendo evidente el impacto del tipo de mapeo y la política de reemplazo en el rendimiento (Hit Rate / Miss Rate).

 Funcionalidades implementadas

| Característica | Detalle |
|---|---|
| Mapeo Directo | Cada bloque va a una línea fija (`bloque % numLineas`). Demuestra conflict misses. |
| Mapeo Totalmente Asociativo | Cualquier bloque puede ir a cualquier línea. Requiere política de reemplazo. |
| Mapeo Por Conjuntos (2-way) | Divide la caché en conjuntos de 2 vías. Equilibrio entre los dos anteriores. |
| Política FIFO | Expulsa el bloque que lleva más tiempo cargado. El contador no se actualiza en HIT. |
| Política LRU | Expulsa el bloque menos recientemente usado. El contador se actualiza en cada acceso. |
| Política Random | Expulsa un bloque aleatoriamente. |
| Tabla de estado | Visualiza el estado de la caché con colores: verde = línea válida, gris = vacía. |
| Log HIT/MISS | Registro detallado de cada acceso con dirección, bloque, línea y resultado. |
| Estadísticas | Hit Rate, Miss Rate, total de referencias, HITs y MISSes. |
| Validación de entrada | Detecta parámetros inválidos con mensajes descriptivos. |

---

 Requisitos del sistema

- Java SE 11 o superior (probado con JDK 17 y JDK 21)
- NetBeans IDE 17+ (recomendado para abrir y compilar el proyecto)
- Sistema operativo: Windows, Linux o macOS

---

 Cómo ejecutar el proyecto

 Opción A — NetBeans (recomendado)

```
1. Abrir NetBeans IDE
2. File → Open Project → seleccionar la carpeta simulador-Cache/
3. Click derecho en el proyecto → Clean and Build
4. Run Project (F6) o click derecho → Run
```

 Opción B — Línea de comandos (Maven/Ant)

```bash
# Desde la raíz del proyecto
ant clean build run
```

 Opción C — JAR compilado

```bash
java -jar dist/simulador-Cache.jar
```

---

 Cómo usar el simulador

1. Tamaño Caché: tamaño total en bytes (ej: `16`)
2. Tamaño Bloque: bytes por bloque (ej: `4`)
3. Número de Líneas: cantidad de líneas de la caché (ej: `4`)
4. Referencias: secuencia de direcciones separadas por espacios o comas (ej: `0 4 8 12 0 4`)
5. Tipo de Mapeo: Directo / Asociativo / Por Conjuntos
6. Política: FIFO / LRU / Random
7. Presionar Simular

 Ejemplos de prueba verificados

| Mapeo | Política | Referencias | Líneas | Block | HITs | Hit Rate |
|---|---|---|---|---|---|---|
| Directo | FIFO | `0 4 8 12 0 4 8 12` | 4 | 4 | 4 | 50% |
| Directo | FIFO | `0 8 0 8 0 8` | 2 | 4 | 0 | 0% (thrashing) |
| Asociativo | LRU | `0 4 8 0 4 12 0 4` | 3 | 4 | 4 | 50% |
| Asociativo | FIFO | `0 4 8 0 4 12 0 4` | 3 | 4 | 2 | 25% |
| Por Conjuntos | LRU | `0 4 8 12 0 4 8 12` | 4 | 4 | 4 | 50% |

---

 Estructura del proyecto

```
simulador-Cache/
├── src/
│   ├── Main.java                        ← Punto de entrada
│   ├── gui/
│   │   └── MainWindow.java              ← Vista Swing (patrón MVC)
│   ├── controller/
│   │   └── Controller.java             ← Controlador MVC
│   ├── simulator/
│   │   └── CacheSimulador.java         ← Motor de simulación (lógica central)
│   ├── model/
│   │   └── CacheLine.java              ← Modelo de datos de una línea
│   ├── mapping/
│   │   └── Mapping.java                ← Enum: DIRECT | ASSOCIATIVE | SET
│   └── policy/
│       └── Policy.java                 ← Enum: FIFO | LRU | RANDOM
├── build/                              ← Clases compiladas (generado)
├── nbproject/                          ← Configuración NetBeans
├── build.xml                           ← Script Ant
└── README.md
```

---

 Arquitectura del código

El proyecto sigue el patrón Modelo-Vista-Controlador (MVC):

```
MainWindow (Vista)          Controller              CacheSimulador (Modelo)
─────────────────    ─────────────────────────    ──────────────────────────
Captura eventos  →   Valida parámetros        →   Ejecuta la simulación
Muestra tabla    ←   Actualiza componentes UI ←   Retorna logs y estadísticas
```

 Decisiones de diseño clave

- Enums para Mapping y Policy: type-safety, evita comparaciones de String propensas a errores.
- Contador unificado FIFO/LRU: ambas políticas usan el mismo campo `counter`, diferenciadas únicamente por cuándo se actualiza (en HIT para LRU, solo en MISS para FIFO).
- Arrays separados para SET: `CacheLine[] cache` para mapeo directo/asociativo y `CacheLine[][] setCache` para por conjuntos, manteniendo claridad semántica.
- DefaultTableModel dinámico: el número y tipo de columnas cambia según el mapeo (4 columnas para directo/asociativo, 5 para conjuntos).

---

 Fórmulas implementadas

 Mapeo Directo
```
índice_línea = bloque % numLineas
tag          = bloque / numLineas
```

 Mapeo Por Conjuntos (2-way)
```
numConjuntos = numLineas / 2
conjunto     = bloque % numConjuntos
tag          = bloque / numConjuntos
```

 Cálculo de estadísticas
```
Hit Rate  = (HITs / total) × 100
Miss Rate = (MISSes / total) × 100
```

---

 Tecnologías utilizadas

| Tecnología 		| Versión 	| Uso 				|
_________________________________________________________________
| Java SE 		| 11+ 		| Lenguaje principal 		|
| Swing (javax.swing) 	| JDK built-in 	| Interfaz gráfica 		|
| NetBeans Form Editor 	| 17+ 		| Diseño visual del formulario 	|
| Apache Ant 		| 1.10+ 	| Build system |

---

 Autores

Juan David Figueroa Patiño
Miguel Alejandro Mejia Ocampo
Cristhofer Naranjo Soto