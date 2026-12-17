package bdl.lexer;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// pruebas del lexer, los casos salen de docs/04, 05 y 06
// se corren con mvn test dentro de backend
class LexerTest {

    // 01 Metodos de ayuda

    // tipos de token sin el EOF
    private List<TipoToken> tipos(String codigo) {
        List<TipoToken> lista = new ArrayList<>();
        for (Token t : new Lexer(codigo).analizar().tokens()) {
            if (t.tipo() != TipoToken.EOF) {
                lista.add(t.tipo());
            }
        }
        return lista;
    }

    // lexemas sin el EOF
    private List<String> lexemas(String codigo) {
        List<String> lista = new ArrayList<>();
        for (Token t : new Lexer(codigo).analizar().tokens()) {
            if (t.tipo() != TipoToken.EOF) {
                lista.add(t.lexema());
            }
        }
        return lista;
    }

    // solo los codigos de error
    private List<String> errores(String codigo) {
        List<String> lista = new ArrayList<>();
        for (ErrorLexico e : new Lexer(codigo).analizar().errores()) {
            lista.add(e.codigo());
        }
        return lista;
    }

    // que salga un solo token de ese tipo y sin errores
    private void esUnSoloToken(String codigo, TipoToken esperado) {
        assertEquals(List.of(esperado), tipos(codigo), "tipos de: " + codigo);
        assertEquals(List.of(codigo), lexemas(codigo), "lexema de: " + codigo);
        assertEquals(List.of(), errores(codigo), "errores de: " + codigo);
    }

    // 02 Reservadas e identificadores

    @Test
    void reconoceTodasLasPalabrasReservadas() {
        for (TipoToken reservada : PalabrasReservadas.todas()) {
            esUnSoloToken(reservada.palabra(), reservada);
        }
    }

    @Test
    void hayVeintitresPalabrasReservadas() {
        assertEquals(23, PalabrasReservadas.todas().size());
    }

    @Test
    void identificadores() {
        esUnSoloToken("temp", TipoToken.ID);
        esUnSoloToken("Tropical01", TipoToken.ID);
        esUnSoloToken("_tmp", TipoToken.ID);
    }

    @Test
    void palabraMasLargaQueReservadaEsIdentificador() {
        // sensorAgua tiene que salir completo, no sensor + Agua
        esUnSoloToken("sensorAgua", TipoToken.ID);
    }

    @Test
    void distingueMayusculas() {
        esUnSoloToken("dome", TipoToken.PR_DOME);
        esUnSoloToken("Dome", TipoToken.ID);
    }

    @Test
    void identificadorNoEmpiezaConDigito() {
        // 1abc es LEX-008
        assertEquals(List.of(), tipos("1abc"));
        assertEquals(List.of("LEX-008"), errores("1abc"));
    }

    // 03 Numeros y unidades

    @Test
    void literalesNumericosConUnidad() {
        esUnSoloToken("25", TipoToken.LIT_ENTERO);
        esUnSoloToken("25.5", TipoToken.LIT_REAL);
        esUnSoloToken("30C", TipoToken.LIT_TEMP);
        esUnSoloToken("25.5C", TipoToken.LIT_TEMP);
        esUnSoloToken("40%", TipoToken.LIT_HUMEDAD);
        esUnSoloToken("80.5%", TipoToken.LIT_HUMEDAD);
        esUnSoloToken("500ms", TipoToken.LIT_TIEMPO);
        esUnSoloToken("5s", TipoToken.LIT_TIEMPO);
        esUnSoloToken("10min", TipoToken.LIT_TIEMPO);
        esUnSoloToken("2h", TipoToken.LIT_TIEMPO);
        esUnSoloToken("500lx", TipoToken.LIT_LUZ);
        esUnSoloToken("250.5lx", TipoToken.LIT_LUZ);
        esUnSoloToken("800ppm", TipoToken.LIT_CO2);
    }

    @Test
    void numeroSeguidoDeEspacioOSimboloNoEsError() {
        // si hay espacio ya es otro token
        assertEquals(List.of("10", "m"), lexemas("10 m"));
        assertEquals(List.of("30C", ";"), lexemas("30C;"));
        assertEquals(List.of("5min", ")"), lexemas("5min)"));
        assertEquals(List.of(), errores("10 m"));
    }

    @Test
    void unidadAMediasOLetraPegadaEsLex008() {
        // antes esto lo agarraba el sintactico, ahora ya es error del lexico
        assertEquals(List.of("LEX-008"), errores("10m"));         // unidad a medias
        assertEquals(List.of("LEX-008"), errores("500l"));
        assertEquals(List.of("LEX-008"), errores("800pp"));
        assertEquals(List.of("LEX-008"), errores("10sensor"));    // 10s + ensor
        assertEquals(List.of("LEX-008"), errores("30Celsius"));   // 30C + elsius
        assertEquals(List.of("LEX-008"), errores("30c"));         // la unidad es C mayuscula
        assertEquals(List.of("LEX-008"), errores("1.5h"));        // tiempo solo con enteros
        assertEquals(List.of("LEX-008"), errores("800.5ppm"));    // CO2 solo con enteros
        assertEquals(List.of("LEX-008"), errores("25C3"));        // digito pegado a la unidad
    }

    @Test
    void signoNegativoLoResuelveElSintactico() {
        // el - sale aparte
        assertEquals(List.of(TipoToken.ID, TipoToken.OP_REL, TipoToken.OP_ARIT, TipoToken.LIT_TEMP),
                tipos("temp < -5C"));
    }

    // 04 Ubicacion y texto

    @Test
    void ubicaciones() {
        esUnSoloToken("@A1", TipoToken.LIT_UBICACION);
        esUnSoloToken("@AA10", TipoToken.LIT_UBICACION);
    }

    @Test
    void textos() {
        esUnSoloToken("\"Alerta\"", TipoToken.LIT_TEXTO);
        esUnSoloToken("\"\"", TipoToken.LIT_TEXTO);
        // los 4 escapes que si valen
        esUnSoloToken("\"dijo \\\"hola\\\"\"", TipoToken.LIT_TEXTO);
        esUnSoloToken("\"a\\\\b\\nc\\td\"", TipoToken.LIT_TEXTO);
    }

    // 05 Operadores y delimitadores

    @Test
    void operadores() {
        for (String op : List.of("<", ">", "<=", ">=", "==", "!=")) {
            esUnSoloToken(op, TipoToken.OP_REL);
        }
        esUnSoloToken("=", TipoToken.OP_ASIG);
        esUnSoloToken("->", TipoToken.OP_DIR);
        for (String op : List.of("+", "-", "*", "/")) {
            esUnSoloToken(op, TipoToken.OP_ARIT);
        }
    }

    @Test
    void delimitadores() {
        esUnSoloToken("{", TipoToken.LLAVE_A);
        esUnSoloToken("}", TipoToken.LLAVE_C);
        esUnSoloToken("(", TipoToken.PAREN_A);
        esUnSoloToken(")", TipoToken.PAREN_C);
        esUnSoloToken(";", TipoToken.PUNTO_COMA);
        esUnSoloToken(",", TipoToken.COMA);
    }

    @Test
    void coincidenciaMasLargaEnOperadores() {
        // -> y >= salen juntos, no separados
        assertEquals(List.of("x", "->", "5min"), lexemas("x->5min"));
        assertEquals(List.of("a", ">=", "b"), lexemas("a>=b"));
    }

    // 06 Comentarios y espacios

    @Test
    void comentariosNoGeneranTokens() {
        assertEquals(List.of("x"), lexemas("// nota\nx"));
        assertEquals(List.of("x", "y"), lexemas("x /* a\nb */ y"));
        assertEquals(List.of("x"), lexemas("x /** varios ** asteriscos **/"));
        assertEquals(List.of(), lexemas("   \t\r\n  "));
    }

    @Test
    void comentariosDeBloqueNoSeAnidan() {
        // se cierra en el primer */ y sobra c * /
        assertEquals(List.of("c", "*", "/"), lexemas("/* a /* b */ c */"));
    }

    // 07 Errores lexicos

    @Test
    void lex001CaracterNoReconocido() {
        assertEquals(List.of("LEX-001"), errores("#"));
        assertEquals(List.of("LEX-001"), errores("$"));
        assertEquals(List.of("LEX-001"), errores(".5"));        // '.' suelto
        assertEquals(List.of("LEX-001"), errores("40 %"));      // '%' suelto
        // se brinca ese caracter y sigue
        assertEquals(List.of("x", "y"), lexemas("x # y"));
    }

    @Test
    void lex002CadenaSinCierre() {
        assertEquals(List.of("LEX-002"), errores("\"Alerta"));
        assertEquals(List.of("LEX-002"), errores("\"fin\\"));
        // sigue en la siguiente linea
        assertEquals(List.of("}"), lexemas("\"Calor;\n}"));
    }

    @Test
    void lex003OperadorIncompleto() {
        assertEquals(List.of("LEX-003"), errores("!"));
        assertEquals(List.of("LEX-003"), errores("! ="));
        assertEquals(List.of("="), lexemas("! ="));   // se descarta solo el '!'
    }

    @Test
    void lex004UbicacionMalFormada() {
        assertEquals(List.of("LEX-004"), errores("@"));
        assertEquals(List.of("LEX-004"), errores("@A"));
        assertEquals(List.of("LEX-004"), errores("@1"));
        assertEquals(List.of("LEX-004"), errores("@a1"));
    }

    @Test
    void lex005LiteralRealIncompleto() {
        assertEquals(List.of("LEX-005"), errores("25."));
        assertEquals(List.of("LEX-005"), errores("25.C"));
        assertEquals(List.of("C"), lexemas("25.C"));   // se descarta "25." y la C es ID
    }

    @Test
    void lex006EscapeInvalido() {
        assertEquals(List.of("LEX-006"), errores("\"a\\x\""));
        // el texto si sale aunque el escape este mal
        assertEquals(List.of(TipoToken.LIT_TEXTO), tipos("\"a\\x\""));
    }

    @Test
    void lex007ComentarioSinCierre() {
        assertEquals(List.of("LEX-007"), errores("/* nota"));
        assertEquals(List.of("LEX-007"), errores("/* casi *"));
        assertEquals(List.of("x"), lexemas("x /* nota"));
    }

    @Test
    void lex008PalabraMalFormada() {
        // un nombre no puede empezar con numero, como en Java
        assertEquals(List.of("LEX-008"), errores("1temp"));
        assertEquals(List.of("LEX-008"), errores("1hola"));      // no se corta en 1h + ola
        assertEquals(List.of("LEX-008"), errores("2_sensor"));
        // se tira la palabra completa
        assertEquals(List.of("sensor", "temperature", "@A1", ";"), lexemas("sensor temperature 1temp @A1;"));
        ErrorLexico error = new Lexer("x = 1temp;").analizar().errores().get(0);
        assertEquals("Error léxico: palabra mal formada '1temp' (un nombre no puede empezar con dígito)", error.mensaje());
        assertEquals(5, error.columna());
    }

    @Test
    void programaSinErroresNoReportaNada() {
        String programa = "dome Tropical01 {\n"
                + "    sensor temperature temp @A1;\n"
                + "    every 10min {\n"
                + "        if (temp > 30C and humedad >= 80.5%) {\n"
                + "            activate ventilador -> 5min;\n"
                + "            alert \"Temperatura elevada\";\n"
                + "        }\n"
                + "    }\n"
                + "}\n";
        assertEquals(List.of(), errores(programa));
    }

    // el ejemplo de docs/06 con todos los errores
    @Test
    void ejemploCompletoDelDoc06() {
        String programa = "sensor temperature temp @A;\n"
                + "if (temp > 25. and humedad ! 40%) {\n"
                + "    alert \"Calor;\n"
                + "}\n"
                + "x = 5 # comentario\n"
                + "log \"a\\x b\";\n"
                + "y = 1temp;\n"
                + "/* falta cerrar";
        List<ErrorLexico> errores = new Lexer(programa).analizar().errores();

        assertEquals(8, errores.size());
        revisarError(errores.get(0), "LEX-004", 1, 25);
        revisarError(errores.get(1), "LEX-005", 2, 12);
        revisarError(errores.get(2), "LEX-003", 2, 28);
        revisarError(errores.get(3), "LEX-002", 3, 11);
        revisarError(errores.get(4), "LEX-001", 5, 7);
        revisarError(errores.get(5), "LEX-006", 6, 7);
        revisarError(errores.get(6), "LEX-008", 7, 5);
        revisarError(errores.get(7), "LEX-007", 8, 1);
    }

    private void revisarError(ErrorLexico error, String codigo, int linea, int columna) {
        assertEquals(codigo, error.codigo());
        assertEquals(linea, error.linea(), codigo + " línea");
        assertEquals(columna, error.columna(), codigo + " columna");
        assertTrue(error.mensaje().startsWith("Error léxico: "));
    }

    // 08 Posicion y tabla de simbolos

    @Test
    void llevaLineaYColumna() {
        // linea 2 columna 5 por los 4 espacios
        List<Token> tokens = new Lexer("dome X {\n    sensor").analizar().tokens();
        Token sensor = tokens.get(3);
        assertEquals(TipoToken.PR_SENSOR, sensor.tipo());
        assertEquals(2, sensor.linea());
        assertEquals(5, sensor.columna());
    }

    @Test
    void tablaDeSimbolos() {
        // aunque se repita es otra fila
        List<Simbolo> simbolos = new Lexer("riego riego\nluz riego").analizar().simbolos();

        assertEquals(4, simbolos.size());
        assertEquals(new Simbolo("riego", "ID", "IDENTIFICADOR", 1, 1, true), simbolos.get(0));
        assertEquals(new Simbolo("riego", "ID", "IDENTIFICADOR", 1, 7, true), simbolos.get(1));
        assertEquals(new Simbolo("luz", "ID", "IDENTIFICADOR", 2, 1, true), simbolos.get(2));
        assertEquals(new Simbolo("riego", "ID", "IDENTIFICADOR", 2, 5, true), simbolos.get(3));
    }

    @Test
    void todosLosTokensEntranALaTablaDeSimbolos() {
        List<Simbolo> simbolos = new Lexer("sensor temperature t @A1;\nt > 30C;").analizar().simbolos();

        // 9 filas, el EOF no cuenta
        assertEquals(9, simbolos.size());
        assertEquals(new Simbolo("sensor", "PR_SENSOR", "PALABRA_RESERVADA", 1, 1, true), simbolos.get(0));
        assertEquals(new Simbolo("@A1", "LIT_UBICACION", "LITERAL", 1, 22, true), simbolos.get(3));
        assertEquals(new Simbolo(";", "PUNTO_COMA", "DELIMITADOR", 1, 25, true), simbolos.get(4));
        assertEquals(new Simbolo(">", "OP_REL", "OPERADOR", 2, 3, true), simbolos.get(6));
        assertEquals(new Simbolo("30C", "LIT_TEMP", "LITERAL", 2, 5, true), simbolos.get(7));
    }

    @Test
    void losErroresTambienEntranALaTablaDeSimbolos() {
        // # y "3." dan error pero igual entran con existe en false
        List<Simbolo> simbolos = new Lexer("x # 3. y").analizar().simbolos();

        assertEquals(4, simbolos.size());
        assertEquals(new Simbolo("x", "ID", "IDENTIFICADOR", 1, 1, true), simbolos.get(0));
        assertEquals(new Simbolo("#", "ERROR", "ERROR", 1, 3, false), simbolos.get(1));
        assertEquals(new Simbolo("3.", "ERROR", "ERROR", 1, 5, false), simbolos.get(2));
        assertEquals(new Simbolo("y", "ID", "IDENTIFICADOR", 1, 8, true), simbolos.get(3));
    }
}
