package bdl.lexer;

// 01 Definicion del record
// un token ya clasificado, ej: "sensor" es PR_SENSOR y "temp" es ID
// es record entonces Java hace solo el constructor y los get
public record Token(
        TipoToken tipo,
        String categoria,
        String lexema,
        int linea,
        int columna
) {}
