package bdl.lexer;

import java.util.ArrayList;
import java.util.List;

// 01 Definicion de la clase
// Lexer de BioDome, agarra el codigo como texto y saca la lista de tokens.
// Va caracter por caracter, se salta espacios y comentarios, y segun el primer
// caracter elige el automata que toca (eso es el q0 del AFD, docs/05).
// Cada leerAlgo() es un automata y los qN de los comentarios son los estados del diagrama.
// Si hay error no se para, lo anota y sigue para sacar todos de una vez
public final class Lexer {

    // 02 Atributos

    private final String codigo;
    private int posicion = 0; // el cursor, en que caracter vamos
    private int linea = 1;
    private int columna = 1;

    private final List<Token> tokens = new ArrayList<>();
    private final List<ErrorLexico> errores = new ArrayList<>();
    private final List<Simbolo> tablaDeSimbolos = new ArrayList<>();

    // 03 Constructor
    public Lexer(String codigo) {
        // por si mandan null desde el front
        this.codigo = (codigo == null) ? "" : codigo;
    }

    // 04 Metodo principal
    public ResultadoLexico analizar() {
        while (true) {
            saltarEspaciosYComentarios();
            if (seAcabo()) {
                break;
            }
            // donde empieza el lexema, lo ocupa la tabla de simbolos
            int inicio = posicion;
            int lin = linea;
            int col = columna;
            int erroresAntes = errores.size();

            Token token = siguienteToken();

            // si no subio el numero de errores entonces salio bien
            boolean existe = (errores.size() == erroresAntes);

            if (token != null) {
                tokens.add(token);
                anotarEnTablaDeSimbolos(token.lexema(), token.tipo().name(), token.categoria(), lin, col, existe);
            } else {
                // hubo error (ya se anoto), igual va a la tabla pero con existe en false
                String leido = codigo.substring(inicio, posicion).trim();
                anotarEnTablaDeSimbolos(leido, "ERROR", "ERROR", lin, col, false);
            }
        }

        // EOF al final para que el parser sepa donde acaba
        tokens.add(new Token(TipoToken.EOF, TipoToken.EOF.categoria(), "", linea, columna));

        return new ResultadoLexico(tokens, errores, tablaDeSimbolos);
    }

    // 05 Estado q0, con el primer caracter se elige el automata

    private Token siguienteToken() {
        char c = caracterActual();

        if (esLetra(c)) {
            return leerPalabra(); // ID o reservada
        }
        if (esDigito(c)) {
            return leerNumero();
        }
        if (c == '@') {
            return leerUbicacion();
        }
        if (c == '"') {
            return leerTexto();
        }
        if (esInicioDeOperador(c)) {
            return leerOperador();
        }
        if (esDelimitador(c)) {
            return leerDelimitador();
        }

        // ningun automata empieza asi, q118 y LEX-001
        int lin = linea;
        int col = columna;
        char leido = avanzar(); // se brinca ese caracter y sigue
        reportarError("LEX-001", "carácter no reconocido '" + leido + "'", lin, col);
        return null;
    }

    // 06 Automata de palabras  L (L | D)*

    private Token leerPalabra() {
        int lin = linea;
        int col = columna;
        String texto = "";

        // q0 -> q1 primera letra
        texto = texto + avanzar();

        // q1 -> q1 mientras sigan letras, digitos o _
        while (!seAcabo() && (esLetra(caracterActual()) || esDigito(caracterActual()))) {
            texto = texto + avanzar();
        }

        // si es reservada gana la reservada
        TipoToken reservada = PalabrasReservadas.buscar(texto);
        if (reservada != null) {
            return crearToken(reservada, texto, lin, col);
        }

        // si no es ID
        return crearToken(TipoToken.ID, texto, lin, col);
    }

    // 07 Tabla de simbolos
    // como en MatrixCore, cada token es una fila aunque se repita

    private void anotarEnTablaDeSimbolos(String lexema, String token, String categoria,
                                         int lin, int col, boolean existe) {
        tablaDeSimbolos.add(new Simbolo(lexema, token, categoria, lin, col, existe));
    }

    // 08 Automata de numeros y unidades
    // entero, real, temp (C), humedad (%), tiempo (ms s min h), luz (lx), co2 (ppm)
    // si despues del numero viene algo pegado tipo "1temp" o "10m" es LEX-008

    private Token leerNumero() {
        int inicio = posicion;
        int lin = linea;
        int col = columna;

        // primero el numero con su unidad
        Token token = leerNumeroYUnidad();
        if (token == null) {
            return null; // ya se reporto LEX-005
        }

        // trae algo pegado? q157, palabra mal formada
        if (!seAcabo() && (esLetra(caracterActual()) || esDigito(caracterActual()))) {
            while (!seAcabo() && (esLetra(caracterActual()) || esDigito(caracterActual()))) {
                avanzar();
            }
            String palabra = codigo.substring(inicio, posicion);
            reportarError("LEX-008", "palabra mal formada '" + palabra
                    + "' (un nombre no puede empezar con dígito)", lin, col);
            return null;
        }

        return token;
    }

    private Token leerNumeroYUnidad() {
        int lin = linea;
        int col = columna;
        String texto = "";

        // q0 -> q119 parte entera
        while (!seAcabo() && esDigito(caracterActual())) {
            texto = texto + avanzar();
        }
        boolean tieneDecimales = false;

        // q119 -> q120 el punto
        if (caracterActual() == '.') {
            if (esDigito(mirar(1))) {
                // q120 -> q121 decimales
                texto = texto + avanzar();
                while (!seAcabo() && esDigito(caracterActual())) {
                    texto = texto + avanzar();
                }
                tieneDecimales = true;
            } else {
                // punto sin decimales, se queda en q120 y es LEX-005
                texto = texto + avanzar();
                reportarError("LEX-005", "literal real incompleto '" + texto + "'", lin, col);
                return null;
            }
        }

        // estas unidades aceptan enteros y reales
        if (caracterActual() == 'C') { // q122
            texto = texto + avanzar();
            return crearToken(TipoToken.LIT_TEMP, texto, lin, col);
        }
        if (caracterActual() == '%') { // q123
            texto = texto + avanzar();
            return crearToken(TipoToken.LIT_HUMEDAD, texto, lin, col);
        }
        if (caracterActual() == 'l' && mirar(1) == 'x') { // q149 q150
            texto = texto + avanzar() + avanzar();
            return crearToken(TipoToken.LIT_LUZ, texto, lin, col);
        }

        if (tieneDecimales) {
            // tiempo y co2 no llevan decimales, "1.5h" termina en LEX-008
            return crearToken(TipoToken.LIT_REAL, texto, lin, col);
        }

        // estas ya son solo para enteros
        if (caracterActual() == 'm' && mirar(1) == 's') { // ms
            texto = texto + avanzar() + avanzar();
            return crearToken(TipoToken.LIT_TIEMPO, texto, lin, col);
        }
        if (caracterActual() == 'm' && mirar(1) == 'i' && mirar(2) == 'n') { // min
            texto = texto + avanzar() + avanzar() + avanzar();
            return crearToken(TipoToken.LIT_TIEMPO, texto, lin, col);
        }
        if (caracterActual() == 's' || caracterActual() == 'h') { // s o h, q124
            texto = texto + avanzar();
            return crearToken(TipoToken.LIT_TIEMPO, texto, lin, col);
        }
        if (caracterActual() == 'p' && mirar(1) == 'p' && mirar(2) == 'm') { // ppm q151-q153
            texto = texto + avanzar() + avanzar() + avanzar();
            return crearToken(TipoToken.LIT_CO2, texto, lin, col);
        }

        // sin unidad se queda en q119 como entero
        // si quedo algo a medias como "10m", leerNumero() lo agarra como LEX-008
        return crearToken(TipoToken.LIT_ENTERO, texto, lin, col);
    }

    // 09 Automata de ubicacion  @ M+ D+

    private Token leerUbicacion() {
        int lin = linea;
        int col = columna;
        String texto = "";

        // q0 -> q127 arroba
        texto = texto + avanzar();

        // q128 mayusculas
        while (!seAcabo() && esMayuscula(caracterActual())) {
            texto = texto + avanzar();
        }
        // q129 digitos
        int digitos = 0;
        while (!seAcabo() && esDigito(caracterActual())) {
            texto = texto + avanzar();
            digitos++;
        }

        // le falto la letra o el numero ("@1", "@A"), LEX-004
        if (texto.length() == 1 || digitos == 0 || !esMayuscula(texto.charAt(1))) {
            reportarError("LEX-004", "ubicación mal formada '" + texto + "'", lin, col);
            return null;
        }
        return crearToken(TipoToken.LIT_UBICACION, texto, lin, col);
    }

    // 10 Automata de texto (entre comillas)

    private Token leerTexto() {
        int lin = linea;
        int col = columna;
        String texto = "";

        // q0 -> q130 comilla que abre
        texto = texto + avanzar();

        while (true) {
            // se acabo la linea y no cerro, LEX-002
            if (seAcabo() || caracterActual() == '\n') {
                reportarError("LEX-002", "cadena sin cierre", lin, col);
                return null;
            }

            char c = caracterActual();

            // q132 comilla que cierra, se acepta
            if (c == '"') {
                texto = texto + avanzar();
                return crearToken(TipoToken.LIT_TEXTO, texto, lin, col);
            }

            // q131 viene un escape
            if (c == '\\') {
                int linEscape = linea;
                int colEscape = columna;
                texto = texto + avanzar();

                if (seAcabo() || caracterActual() == '\n') {
                    // tambien cuenta como cadena sin cierre
                    reportarError("LEX-002", "cadena sin cierre", lin, col);
                    return null;
                }
                char siguiente = avanzar();
                texto = texto + siguiente;
                // solo valen \" \\ \n \t, lo demas es LEX-006
                if (siguiente != '"' && siguiente != '\\' && siguiente != 'n' && siguiente != 't') {
                    // se ignora y sigue leyendo el texto
                    reportarError("LEX-006", "escape inválido '\\" + siguiente + "'", linEscape, colEscape);
                }
                continue;
            }

            // cualquier otra cosa es parte del texto
            texto = texto + avanzar();
        }
    }

    // 11 Automata de operadores
    // < > <= >= == != = -> + - * /  (los comentarios ya se saltaron antes)

    private Token leerOperador() {
        int lin = linea;
        int col = columna;
        char c = avanzar();

        if (c == '<' || c == '>') { // q133
            if (caracterActual() == '=') { // q134
                return crearToken(TipoToken.OP_REL, "" + c + avanzar(), lin, col);
            }
            return crearToken(TipoToken.OP_REL, "" + c, lin, col);
        }
        if (c == '=') { // q135
            if (caracterActual() == '=') {
                return crearToken(TipoToken.OP_REL, "=" + avanzar(), lin, col);
            }
            return crearToken(TipoToken.OP_ASIG, "=", lin, col);
        }
        if (c == '!') { // q136
            if (caracterActual() == '=') {
                return crearToken(TipoToken.OP_REL, "!" + avanzar(), lin, col);
            }
            // el ! solito no existe, LEX-003
            reportarError("LEX-003", "operador incompleto '!'", lin, col);
            return null;
        }
        if (c == '-') { // q137
            if (caracterActual() == '>') { // q138 flecha
                return crearToken(TipoToken.OP_DIR, "-" + avanzar(), lin, col);
            }
            // si es signo negativo lo ve el sintactico
            return crearToken(TipoToken.OP_ARIT, "-", lin, col);
        }
        // + * /  (q139 o q140)
        return crearToken(TipoToken.OP_ARIT, "" + c, lin, col);
    }

    // 12 Automata de delimitadores

    private Token leerDelimitador() {
        int lin = linea;
        int col = columna;
        char c = avanzar();

        TipoToken tipo;
        if (c == '{') {
            tipo = TipoToken.LLAVE_A;
        } else if (c == '}') {
            tipo = TipoToken.LLAVE_C;
        } else if (c == '(') {
            tipo = TipoToken.PAREN_A;
        } else if (c == ')') {
            tipo = TipoToken.PAREN_C;
        } else if (c == ';') {
            tipo = TipoToken.PUNTO_COMA;
        } else {
            tipo = TipoToken.COMA;
        }
        return crearToken(tipo, "" + c, lin, col);
    }

    // 13 Espacios y comentarios, aqui solo se brincan

    private void saltarEspaciosYComentarios() {
        while (!seAcabo()) {
            char c = caracterActual();

            if (esEspacio(c)) { // q148
                avanzar();
            } else if (c == '/' && mirar(1) == '/') { // comentario de linea q141
                while (!seAcabo() && caracterActual() != '\n') {
                    avanzar();
                }
            } else if (c == '/' && mirar(1) == '*') { // comentario de bloque q154
                saltarComentarioDeBloque();
            } else {
                return; // ya hay un token
            }
        }
    }

    private void saltarComentarioDeBloque() {
        int lin = linea;
        int col = columna;
        avanzar(); // el /*
        avanzar();

        while (true) {
            if (seAcabo()) {
                // nunca se cerro, LEX-007
                reportarError("LEX-007", "comentario sin cierre", lin, col);
                return;
            }
            if (caracterActual() == '*' && mirar(1) == '/') { // q156 cierra
                avanzar();
                avanzar();
                return;
            }
            avanzar();
        }
    }

    // 14 Tipos de caracter

    private static boolean esLetra(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_';
    }

    private static boolean esMayuscula(char c) {
        return c >= 'A' && c <= 'Z';
    }

    private static boolean esDigito(char c) {
        return c >= '0' && c <= '9';
    }

    private static boolean esEspacio(char c) {
        return c == ' ' || c == '\t' || c == '\r' || c == '\n';
    }

    private static boolean esInicioDeOperador(char c) {
        return "<>=!-+*/".indexOf(c) >= 0;
    }

    private static boolean esDelimitador(char c) {
        return "{}();,".indexOf(c) >= 0;
    }

    // 15 Mover el cursor

    private boolean seAcabo() {
        return posicion >= codigo.length();
    }

    private char caracterActual() {
        return mirar(0);
    }

    // ve hacia adelante sin mover el cursor, si ya no hay nada regresa '\0'
    private char mirar(int adelante) {
        int i = posicion + adelante;
        if (i >= codigo.length()) {
            return '\0';
        }
        return codigo.charAt(i);
    }

    // avanza uno y lleva la cuenta de linea y columna
    private char avanzar() {
        char c = codigo.charAt(posicion);
        posicion++;
        if (c == '\n') {
            linea++;
            columna = 1;
        } else {
            columna++;
        }
        return c;
    }

    // 16 Crear tokens y errores

    private static Token crearToken(TipoToken tipo, String lexema, int linea, int columna) {
        return new Token(tipo, tipo.categoria(), lexema, linea, columna);
    }

    private void reportarError(String codigoError, String descripcion, int lin, int col) {
        errores.add(new ErrorLexico(codigoError, "Error léxico: " + descripcion, lin, col));
    }
}
