package bdl.parser;

// 01 Definicion del record
// lo que se saca de cada declaracion para completar la tabla de simbolos
// (categoria, tipo y ubicacion, que el lexico no sabe). El dome entra como "domo"
public record Declaracion(
        String nombre,
        String categoria,
        String tipo,
        String ubicacion,
        int linea
) {}
