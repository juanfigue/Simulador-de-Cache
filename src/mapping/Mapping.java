package mapping;

/**
 * Tipos de mapeo de caché soportados:
 *  - DIRECT      : mapeo directo (1 línea posible por bloque).
 *  - ASSOCIATIVE : totalmente asociativo (cualquier línea).
 *  - SET         : por conjuntos 2-vías (2-way set associative).
 */
public enum Mapping {
    DIRECT,
    ASSOCIATIVE,
    SET
}