package bdl.lexer;

// 01 Definicion del record
// error del lexico, la linea y columna son de donde empezo
// LEX-001 caracter raro, LEX-002 cadena sin cerrar, LEX-003 operador incompleto,
// LEX-004 ubicacion mal, LEX-005 real incompleto, LEX-006 escape invalido,
// LEX-007 comentario sin cerrar, LEX-008 palabra mal formada
public record ErrorLexico(
        String codigo,
        String mensaje,
        int linea,
        int columna
) {}
