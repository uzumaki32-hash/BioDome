package bdl.lexer;

// 01 Definicion del record
// una fila de la tabla de simbolos, entra todo lo que lee el lexico
// (lo que tuvo error tambien, con existe en false)
public record Simbolo(
        String lexema,
        String token,
        String categoria,
        int linea,
        int columna,
        boolean existe
) {}
