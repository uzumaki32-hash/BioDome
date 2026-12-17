package bdl.parser;

import java.util.List;

// 01 Definicion del record
// lo que regresa el sintactico, derivacion viene en null si hubo errores
public record ResultadoSintactico(
        Nodo arbol,
        Nodo derivacion,
        List<ErrorSintactico> errores,
        List<Declaracion> declaraciones
) {}
