package model;

/**
 * Representa una línea individual dentro de la caché.
 * Almacena el bit de validez, el tag y el número de bloque,
 * más un contador usado por las políticas LRU y FIFO.
 */
public class CacheLine {

    private boolean valid;       // ¿Contiene datos válidos?
    private int tag;             // Tag del bloque almacenado
    private int blockNumber;     // Número de bloque completo
    private int counter;         // Orden de carga (FIFO) o último acceso (LRU)

    public CacheLine() {
        reset();
    }

    /** Reinicia la línea a estado vacío. */
    public void reset() {
        this.valid       = false;
        this.tag         = -1;
        this.blockNumber = -1;
        this.counter     = 0;
    }

    // ── Getters y Setters ──────────────────────────────────────────────────

    public boolean isValid()              { return valid; }
    public void    setValid(boolean v)    { this.valid = v; }

    public int  getTag()                  { return tag; }
    public void setTag(int tag)           { this.tag = tag; }

    public int  getBlockNumber()          { return blockNumber; }
    public void setBlockNumber(int bn)    { this.blockNumber = bn; }

    public int  getCounter()              { return counter; }
    public void setCounter(int c)         { this.counter = c; }
}