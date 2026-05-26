package policy;

/**
 * Políticas de reemplazo disponibles para el simulador.
 *  - FIFO   : expulsa el bloque cargado hace más tiempo.
 *  - LRU    : expulsa el bloque usado hace más tiempo.
 *  - RANDOM : expulsa un bloque al azar.
 */
public enum Policy {
    FIFO,
    LRU,
    RANDOM
}