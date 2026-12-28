package pe.saly.core.shared.infrastructure;

/**
 * Errores técnicos mínimos del kit base (D2): los únicos códigos que existen mientras el proyecto no tenga su
 * catálogo de errores de la Fase 1. Su texto visible está pendiente de copy.
 */
enum TechnicalError {
    INVALID_DATA,
    FORBIDDEN,
    NOT_FOUND,
    INTERNAL_ERROR,
    SERVICE_UNAVAILABLE,
    TIMEOUT;

    /** El código que corresponde a un estado HTTP de error. */
    static TechnicalError forStatus(int status) {
        return switch (status) {
            case 401, 403 -> FORBIDDEN;
            case 404 -> NOT_FOUND;
            case 503 -> SERVICE_UNAVAILABLE;
            case 504 -> TIMEOUT;
            default -> status < 500 ? INVALID_DATA : INTERNAL_ERROR;
        };
    }
}
