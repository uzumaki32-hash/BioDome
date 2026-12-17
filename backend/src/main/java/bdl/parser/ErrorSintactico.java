package bdl.parser;

// 01 Definicion del record
// error sintactico, los tokens estan bien pero en mal orden
// SIN-001 falta algo, SIN-002 tipo invalido, SIN-003 instruccion no valida,
// SIN-004 condicion mal, SIN-005 algo despues del dome, SIN-006 declaracion despues de every
public record ErrorSintactico(
        String codigo,
        String mensaje,
        int linea,
        int columna
) {}
