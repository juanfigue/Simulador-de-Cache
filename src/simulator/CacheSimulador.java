package simulator;

import mapping.Mapping;
import model.CacheLine;
import policy.Policy;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Motor de simulación de caché.
 *
 * Soporta:
 *   Mapeo  → Directo | Totalmente Asociativo | Por Conjuntos (2-vías)
 *   Política → FIFO | LRU | Random
 *
 * Cómo funciona el contador para las políticas:
 *   - FIFO : el contador se asigna SOLO al cargar el bloque (miss).
 *            No cambia en hits. Víctima = menor contador (cargado primero).
 *   - LRU  : el contador se actualiza en CADA acceso (hit o miss).
 *            Víctima = menor contador (accedido menos recientemente).
 *   - RANDOM: se elige una línea válida al azar; el contador no importa.
 */
public class CacheSimulador {

    // ── Configuración ─────────────────────────────────────────────────────

    private final int     numLines;
    private final int     blockSize;
    private final Mapping mappingType;
    private final Policy  policyType;

    /** Para SET: número de conjuntos = numLines / 2  */
    private final int numSets;
    /** Vías por conjunto (fijo en 2 para este simulador) */
    private static final int WAYS = 2;

    // ── Estado de la caché ────────────────────────────────────────────────

    /** Usado en DIRECT y ASSOCIATIVE: array lineal de líneas. */
    private CacheLine[] cache;

    /** Usado en SET: [conjunto][vía] */
    private CacheLine[][] setCache;

    // ── Estadísticas ──────────────────────────────────────────────────────

    private int hits   = 0;
    private int misses = 0;
    private int globalCounter = 0;   // Contador global monotónico

    private final List<String> hitLog       = new ArrayList<>();
    private final List<String> missLog      = new ArrayList<>();
    private final List<String> resultadosLog = new ArrayList<>();

    private final Random random = new Random();

    // ── Constructor ───────────────────────────────────────────────────────

    public CacheSimulador(int numLines, int blockSize,
                          Mapping mappingType, Policy policyType) {
        this.numLines    = numLines;
        this.blockSize   = blockSize;
        this.mappingType = mappingType;
        this.policyType  = policyType;
        this.numSets     = numLines / WAYS;

        inicializarCache();
    }

    private void inicializarCache() {
        if (mappingType == Mapping.SET) {
            setCache = new CacheLine[numSets][WAYS];
            for (int s = 0; s < numSets; s++)
                for (int w = 0; w < WAYS; w++)
                    setCache[s][w] = new CacheLine();
        } else {
            cache = new CacheLine[numLines];
            for (int i = 0; i < numLines; i++)
                cache[i] = new CacheLine();
        }
    }

    // ── Punto de entrada principal ────────────────────────────────────────

    /**
     * Procesa la secuencia de referencias y registra hits/misses.
     * @param referencias arreglo de direcciones de memoria a acceder.
     */
    public void simular(int[] referencias) {
        hits = 0;
        misses = 0;
        globalCounter = 0;
        hitLog.clear();
        missLog.clear();
        resultadosLog.clear();
        inicializarCache();

        for (int direccion : referencias) {
            globalCounter++;
            int numeroBloque = direccion / blockSize;
            boolean esHit;

            esHit = switch (mappingType) {
                case DIRECT -> simularDirecto(direccion, numeroBloque);
                case ASSOCIATIVE -> simularAsociativo(direccion, numeroBloque);
                case SET -> simularPorConjuntos(direccion, numeroBloque);
                default -> false;
            };

            if (esHit) hits++;
            else       misses++;
        }
    }

    // ── Mapeo Directo ─────────────────────────────────────────────────────

    /**
     * Mapeo Directo: cada bloque tiene exactamente una línea posible.
     * La política de reemplazo NO aplica (no hay elección).
     *   índice = bloque % numLines
     *   tag    = bloque / numLines
     */
    private boolean simularDirecto(int dir, int bloque) {
        int indice = bloque % numLines;
        int tag    = bloque / numLines;

        if (cache[indice].isValid() && cache[indice].getTag() == tag) {
            // ✓ HIT
            String msg = String.format("Dir: %4d | Bloque: %3d → Línea: %2d | ✓ HIT", dir, bloque, indice);
            hitLog.add(msg);
            resultadosLog.add("HIT  | " + msg);
            return true;
        }

        // ✗ MISS — reemplazar directamente (sin elección de víctima)
        cache[indice].setValid(true);
        cache[indice].setTag(tag);
        cache[indice].setBlockNumber(bloque);
        String msg = String.format("Dir: %4d | Bloque: %3d → Línea: %2d | ✗ MISS", dir, bloque, indice);
        missLog.add(msg);
        resultadosLog.add("MISS | " + msg);
        return false;
    }

    // ── Mapeo Totalmente Asociativo ───────────────────────────────────────

    /**
     * Asociativo: el bloque puede ir a cualquier línea.
     * Se busca en todas; si no está, se aplica la política para elegir víctima.
     */
    private boolean simularAsociativo(int dir, int bloque) {
        // Buscar en todas las líneas
        for (int i = 0; i < numLines; i++) {
            if (cache[i].isValid() && cache[i].getBlockNumber() == bloque) {
                // ✓ HIT
                if (policyType == Policy.LRU)
                    cache[i].setCounter(globalCounter);   // LRU: actualizar en hit

                String msg = String.format("Dir: %4d | Bloque: %3d → Línea: %2d | ✓ HIT", dir, bloque, i);
                hitLog.add(msg);
                resultadosLog.add("HIT  | " + msg);
                return true;
            }
        }

        // ✗ MISS — elegir víctima y cargar
        int victima = elegirVictima(cache, numLines);
        cache[victima].setValid(true);
        cache[victima].setBlockNumber(bloque);
        cache[victima].setTag(bloque);          // En asociativo, tag = bloque completo
        cache[victima].setCounter(globalCounter);

        String msg = String.format("Dir: %4d | Bloque: %3d → Línea: %2d | ✗ MISS", dir, bloque, victima);
        missLog.add(msg);
        resultadosLog.add("MISS | " + msg);
        return false;
    }

    // ── Mapeo Por Conjuntos (2-vías) ──────────────────────────────────────

    /**
     * Set Associative (2-way): la caché se divide en numSets conjuntos,
     * cada uno con 2 vías. El bloque puede ir a cualquier vía de SU conjunto.
     *   conjunto = bloque % numSets
     *   tag      = bloque / numSets
     */
    private boolean simularPorConjuntos(int dir, int bloque) {
        int conjunto = bloque % numSets;
        int tag      = bloque / numSets;

        // Buscar en las vías del conjunto
        for (int w = 0; w < WAYS; w++) {
            if (setCache[conjunto][w].isValid() && setCache[conjunto][w].getTag() == tag) {
                // ✓ HIT
                if (policyType == Policy.LRU)
                    setCache[conjunto][w].setCounter(globalCounter);

                String msg = String.format(
                    "Dir: %4d | Bloque: %3d → Conjunto: %2d | Vía: %d | ✓ HIT",
                    dir, bloque, conjunto, w);
                hitLog.add(msg);
                resultadosLog.add("HIT  | " + msg);
                return true;
            }
        }

        // ✗ MISS — elegir vía víctima dentro del conjunto
        int victima = elegirVictimaEnConjunto(conjunto);
        setCache[conjunto][victima].setValid(true);
        setCache[conjunto][victima].setTag(tag);
        setCache[conjunto][victima].setBlockNumber(bloque);
        setCache[conjunto][victima].setCounter(globalCounter);

        String msg = String.format(
            "Dir: %4d | Bloque: %3d → Conjunto: %2d | Vía: %d | ✗ MISS",
            dir, bloque, conjunto, victima);
        missLog.add(msg);
        resultadosLog.add("MISS | " + msg);
        return false;
    }

    // ── Selección de víctima ──────────────────────────────────────────────

    /**
     * Elige qué línea reemplazar según la política configurada.
     * Primero busca una línea inválida (vacía); si no hay, aplica la política.
     */
    private int elegirVictima(CacheLine[] lineas, int cantidad) {
        // Prioridad: línea vacía
        for (int i = 0; i < cantidad; i++)
            if (!lineas[i].isValid()) return i;

        // Todas ocupadas → aplicar política
        switch (policyType) {
            case FIFO:
            case LRU:
                // Ambas usan mínimo contador (la diferencia está en cuándo se actualiza)
                int minIdx = 0;
                for (int i = 1; i < cantidad; i++)
                    if (lineas[i].getCounter() < lineas[minIdx].getCounter())
                        minIdx = i;
                return minIdx;

            case RANDOM:
                return random.nextInt(cantidad);

            default:
                return 0;
        }
    }

    /** Igual que elegirVictima pero opera sobre las vías de un conjunto. */
    private int elegirVictimaEnConjunto(int conjunto) {
        // Buscar vía vacía
        for (int w = 0; w < WAYS; w++)
            if (!setCache[conjunto][w].isValid()) return w;

        switch (policyType) {
            case FIFO:
            case LRU:
                int minVia = 0;
                for (int w = 1; w < WAYS; w++)
                    if (setCache[conjunto][w].getCounter() < setCache[conjunto][minVia].getCounter())
                        minVia = w;
                return minVia;

            case RANDOM:
                return random.nextInt(WAYS);

            default:
                return 0;
        }
    }

    // ── Getters de resultados ─────────────────────────────────────────────

    public int    getHits()    { return hits; }
    public int    getMisses()  { return misses; }
    public int    getTotal()   { return hits + misses; }

    public double getHitRate() {
        return getTotal() == 0 ? 0.0 : (hits  * 100.0) / getTotal();
    }
    public double getMissRate() {
        return getTotal() == 0 ? 0.0 : (misses * 100.0) / getTotal();
    }

    public List<String> getHitLog()        { return hitLog; }
    public List<String> getMissLog()       { return missLog; }
    public List<String> getResultadosLog() { return resultadosLog; }

    // ── Getters del estado de caché (para la tabla) ───────────────────────

    public CacheLine[]   getCache()       { return cache; }
    public CacheLine[][] getSetCache()    { return setCache; }
    public int           getNumLines()    { return numLines; }
    public int           getNumSets()     { return numSets; }
    public int           getWays()        { return WAYS; }
    public Mapping       getMappingType() { return mappingType; }
}