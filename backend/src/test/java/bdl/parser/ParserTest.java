package bdl.parser;

import bdl.lexer.Lexer;
import bdl.lexer.TipoToken;
import bdl.lexer.Token;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// pruebas del parser, cada una pasa por lexer y parser (casos de docs/14)
// forma() pasa el arbol a texto para compararlo facil, ej: comparacion >(ID temp, LIT_TEMP 30C)
class ParserTest {

    // 01 Metodos de ayuda

    private ResultadoSintactico analizar(String codigo) {
        return new Parser(new Lexer(codigo).analizar().tokens()).analizar();
    }

    // solo los codigos SIN-xxx
    private List<String> errores(String codigo) {
        List<String> lista = new ArrayList<>();
        for (ErrorSintactico e : analizar(codigo).errores()) {
            lista.add(e.codigo());
        }
        return lista;
    }

    // envuelve las instrucciones en un dome y un every
    private String dentroDeEvery(String instrucciones) {
        return "dome D {\n sensor temperature temp @A1;\n every 1min {\n" + instrucciones + "\n }\n}";
    }

    // arbol a texto
    private String forma(Nodo nodo) {
        String texto = nodo.tipo();
        if (!nodo.valor().isEmpty()) {
            texto += " " + nodo.valor();
        }
        if (!nodo.hijos().isEmpty()) {
            List<String> hijos = new ArrayList<>();
            for (Nodo hijo : nodo.hijos()) {
                hijos.add(forma(hijo));
            }
            texto += "(" + String.join(", ", hijos) + ")";
        }
        return texto;
    }

    // la condicion del primer if
    private String condicionDelPrimerIf(String condicion) {
        ResultadoSintactico r = analizar(dentroDeEvery("if (" + condicion + ") { log \"x\"; }"));
        assertEquals(List.of(), r.errores(), "la condición debía ser válida: " + condicion);
        Nodo dome = r.arbol().hijos().get(0);
        Nodo every = dome.hijos().get(1);
        Nodo si = every.hijos().get(0);
        Nodo nodoCondicion = si.hijos().get(0);
        return forma(nodoCondicion.hijos().get(0));
    }

    // 02 Programas correctos

    @Test
    void elEjemploInvernaderoNoTieneErrores() throws Exception {
        String codigo = Files.readString(Path.of("../ejemplos/Invernadero.bdl"));
        ResultadoSintactico r = analizar(codigo);
        assertEquals(List.of(), r.errores());
        // dome + 8 declaraciones
        assertEquals(9, r.declaraciones().size());
    }

    @Test
    void programaMinimo() {
        ResultadoSintactico r = analizar("dome Vacio { }");
        assertEquals(List.of(), r.errores());
        assertEquals("programa(dome Vacio)", forma(r.arbol()));
    }

    @Test
    void declaracionesEnElArbol() {
        ResultadoSintactico r = analizar("dome D {\n sensor temperature temp @A1;\n actuator irrigation riego @B1;\n}");
        assertEquals(List.of(), r.errores());
        assertEquals("programa(dome D("
                + "sensor temp(tipo temperature, ubicación @A1), "
                + "actuator riego(tipo irrigation, ubicación @B1)))", forma(r.arbol()));
    }

    @Test
    void declaracionesParaLaTablaDeSimbolos() {
        List<Declaracion> d = analizar("dome D {\n sensor temperature temp @A1;\n actuator irrigation riego @B1;\n}").declaraciones();
        assertEquals(new Declaracion("D", "domo", "", "", 1), d.get(0));
        assertEquals(new Declaracion("temp", "sensor", "temperature", "@A1", 2), d.get(1));
        assertEquals(new Declaracion("riego", "actuador", "irrigation", "@B1", 3), d.get(2));
    }

    @Test
    void todasLasInstrucciones() {
        ResultadoSintactico r = analizar(dentroDeEvery(
                "activate riego -> 5min;\n activate luz;\n deactivate riego;\n alert \"Calor\";\n log \"ok\";"));
        assertEquals(List.of(), r.errores());
        Nodo every = r.arbol().hijos().get(0).hijos().get(1);
        assertEquals("every 1min("
                + "activate riego(duración 5min), activate luz, deactivate riego, "
                + "alert \"Calor\", log \"ok\")", forma(every));
    }

    @Test
    void ifConElse() {
        ResultadoSintactico r = analizar(dentroDeEvery("if (temp > 30C) { activate v; } else { deactivate v; }"));
        assertEquals(List.of(), r.errores());
        Nodo si = r.arbol().hijos().get(0).hijos().get(1).hijos().get(0);
        assertEquals("if(condición(comparación >(ID temp, LIT_TEMP 30C)), "
                + "entonces(activate v), sino(deactivate v))", forma(si));
    }

    @Test
    void ifAnidado() {
        ResultadoSintactico r = analizar(dentroDeEvery("if (true) { if (false) { log \"x\"; } }"));
        assertEquals(List.of(), r.errores());
    }

    // 03 Condiciones

    @Test
    void andSeHaceAntesQueOr() {
        assertEquals("or(comparación >(ID a, LIT_ENTERO 1), "
                        + "and(comparación >(ID b, LIT_ENTERO 2), comparación >(ID c, LIT_ENTERO 3)))",
                condicionDelPrimerIf("a > 1 or b > 2 and c > 3"));
    }

    @Test
    void parentesisCambianElOrden() {
        assertEquals("and(or(comparación >(ID a, LIT_ENTERO 1), comparación >(ID b, LIT_ENTERO 2)), "
                        + "comparación >(ID c, LIT_ENTERO 3))",
                condicionDelPrimerIf("(a > 1 or b > 2) and c > 3"));
    }

    @Test
    void notSeAplicaAlFactor() {
        assertEquals("not(comparación >=(ID luz, LIT_LUZ 500lx))",
                condicionDelPrimerIf("not (luz >= 500lx)"));
    }

    @Test
    void signoNegativo() {
        // el - y el 5C se juntan aqui (docs/08)
        assertEquals("comparación <(ID temp, LIT_TEMP -5C)", condicionDelPrimerIf("temp < -5C"));
    }

    @Test
    void booleanos() {
        assertEquals("or(booleano true, booleano false)", condicionDelPrimerIf("true or false"));
    }

    @Test
    void todosLosNumerosSePuedenComparar() {
        assertEquals("comparación ==(LIT_HUMEDAD 80.5%, LIT_CO2 400ppm)", condicionDelPrimerIf("80.5% == 400ppm"));
        assertEquals("comparación !=(LIT_REAL 2.5, LIT_ENTERO 3)", condicionDelPrimerIf("2.5 != 3"));
    }

    // 04 Errores

    @Test
    void sin001FaltaPuntoYComa() {
        ResultadoSintactico r = analizar("dome D {\n sensor temperature temp @A1\n sensor humidity hum @A2;\n}");
        assertEquals(1, r.errores().size());
        ErrorSintactico e = r.errores().get(0);
        assertEquals("SIN-001", e.codigo());
        assertEquals("Error sintáctico: Se esperaba ';' al final de la declaración y llegó 'sensor'", e.mensaje());
        assertEquals(3, e.linea());   // se nota en el token siguiente
        assertEquals(2, e.columna());
        // la que sigue si se reviso
        assertEquals(3, r.declaraciones().size());
    }

    @Test
    void sin001FaltaLlaveDeCierre() {
        ResultadoSintactico r = analizar("dome D {\n every 1min {\n log \"x\";\n}");
        assertEquals(List.of("SIN-001"), errores("dome D {\n every 1min {\n log \"x\";\n}"));
        assertEquals("Error sintáctico: Se esperaba '}' para cerrar el bloque de el dome y llegó el fin del archivo",
                r.errores().get(0).mensaje());
    }

    @Test
    void sin001ProgramaVacio() {
        ResultadoSintactico r = analizar("");
        assertEquals(List.of("SIN-001"), errores(""));
        assertEquals("Error sintáctico: Se esperaba 'dome' al inicio del programa y llegó el fin del archivo",
                r.errores().get(0).mensaje());
    }

    @Test
    void sin001FaltaParentesisDelIf() {
        assertEquals(List.of("SIN-001"), errores(dentroDeEvery("if temp > 30C) { log \"x\"; }")));
    }

    @Test
    void sin002TipoDeSensorInvalido() {
        assertEquals(List.of("SIN-002"), errores("dome D { sensor irrigation riego @A1; }"));
        assertEquals(List.of("SIN-002"), errores("dome D { actuator temperature t @A1; }"));
        assertEquals(List.of("SIN-002"), errores("dome D { sensor agua a @A1; }"));
    }

    @Test
    void sin003InstruccionNoValida() {
        assertEquals(List.of("SIN-003"), errores(dentroDeEvery("temp = 5;")));
        assertEquals(List.of("SIN-003"), errores("dome D { activate riego; }")); // fuera de every
    }

    @Test
    void sin003ElseSinIf() {
        ResultadoSintactico r = analizar(dentroDeEvery("else { log \"x\"; }"));
        assertEquals("SIN-003", r.errores().get(0).codigo());
        assertTrue(r.errores().get(0).mensaje().contains("'else' sin su 'if'"));
    }

    @Test
    void sin004CondicionMalFormada() {
        assertEquals(List.of("SIN-004"), errores(dentroDeEvery("if (temp) { log \"x\"; }")));       // sin operador
        assertEquals(List.of("SIN-004"), errores(dentroDeEvery("if (temp > ) { log \"x\"; }")));    // sin valor
        assertEquals(List.of("SIN-004"), errores(dentroDeEvery("if (temp > -hum) { log \"x\"; }"))); // - sin numero
        assertEquals(List.of("SIN-004"), errores(dentroDeEvery("if (temp > 5min) { log \"x\"; }"))); // tiempo no se compara
    }

    @Test
    void sin005TextoDespuesDelDome() {
        assertEquals(List.of("SIN-005"), errores("dome D { } sensor"));
    }

    @Test
    void sin006DeclaracionDespuesDeEvery() {
        ResultadoSintactico r = analizar("dome D {\n every 1min { }\n sensor temperature t @A1;\n}");
        assertEquals(List.of("SIN-006"), errores("dome D {\n every 1min { }\n sensor temperature t @A1;\n}"));
        // la declaracion si se anota
        assertEquals("t", r.declaraciones().get(1).nombre());
    }

    // 05 Modo panico

    @Test
    void encuentraVariosErroresEnUnaPasada() {
        String codigo = """
                dome D {
                    sensor temperature temp @A1
                    sensor agua a @A2;
                    every 1min {
                        activate;
                        if (temp > ) { log "x"; }
                        log "fin";
                    }
                }
                """;
        assertEquals(List.of("SIN-001", "SIN-002", "SIN-001", "SIN-004"), errores(codigo));
    }

    @Test
    void elBloqueDelIfSeRevisaAunqueLaCondicionEsteMal() {
        // tambien sale el error de adentro del bloque
        assertEquals(List.of("SIN-004", "SIN-003"), errores(dentroDeEvery("if (temp >) { = }")));
    }

    // 06 Arbol de derivacion

    // hojas de izquierda a derecha
    private void juntarHojas(Nodo nodo, List<String> hojas) {
        if (nodo.hijos().isEmpty()) {
            hojas.add(nodo.valor());
            return;
        }
        for (Nodo hijo : nodo.hijos()) {
            juntarHojas(hijo, hojas);
        }
    }

    @Test
    void derivacionDeUnaDeclaracion() {
        ResultadoSintactico r = analizar("dome D { sensor temperature temp @A1; }");
        assertEquals(
                "programa(PR_DOME dome, ID D, LLAVE_A {, "
                        + "declaracion(PR_SENSOR sensor, tipoSensor(PR_TEMPERATURE temperature), "
                        + "ID temp, LIT_UBICACION @A1, PUNTO_COMA ;), "
                        + "LLAVE_C }, EOF)",
                forma(r.derivacion()));
    }

    @Test
    void derivacionDeUnaComparacionConNegativo() {
        // condicion, termino, factor y comparacion tienen que salir como reglas
        ResultadoSintactico r = analizar(dentroDeEvery("if (temp > -5C) { log \"x\"; }"));
        Nodo every = r.derivacion().hijos().get(4);
        Nodo bloque = every.hijos().get(2);
        Nodo instruccion = bloque.hijos().get(1);
        Nodo condicion = instruccion.hijos().get(2);
        assertEquals(
                "condicion(termino(factor(comparacion("
                        + "valor(ID temp), OP_REL >, valor(OP_ARIT -, numero(LIT_TEMP 5C))))))",
                forma(condicion));
    }

    @Test
    void lasHojasDelArbolDeDerivacionSonTodosLosTokens() throws Exception {
        // leyendo las hojas en orden sale el mismo programa
        String codigo = Files.readString(Path.of("../ejemplos/Invernadero.bdl"));
        List<String> lexemas = new ArrayList<>();
        for (Token token : new Lexer(codigo).analizar().tokens()) {
            if (token.tipo() != TipoToken.EOF) {
                lexemas.add(token.lexema());
            }
        }
        lexemas.add(""); // EOF

        List<String> hojas = new ArrayList<>();
        juntarHojas(analizar(codigo).derivacion(), hojas);
        assertEquals(lexemas, hojas);
    }

    @Test
    void conErroresNoHayArbolDeDerivacion() {
        assertNull(analizar("dome D { sensor temperature temp @A1 }").derivacion());
    }
}
