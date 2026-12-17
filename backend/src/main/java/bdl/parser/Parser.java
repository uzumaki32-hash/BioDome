package bdl.parser;

import bdl.lexer.TipoToken;
import bdl.lexer.Token;

import java.util.ArrayList;
import java.util.List;

// 01 Definicion de la clase
// Parser de BioDome, revisa que los tokens del lexer vengan en el orden de la gramatica
// y si si, arma el arbol. La gramatica completa esta en docs/14:
//
//   programa     -> dome ID { declaracion* every* } EOF
//   declaracion  -> sensor tipoSensor ID LIT_UBICACION ;
//                 | actuator tipoActuador ID LIT_UBICACION ;
//   every        -> every LIT_TIEMPO bloque
//   bloque       -> { instruccion* }
//   instruccion  -> if ( condicion ) bloque [ else bloque ]
//                 | activate ID [ -> LIT_TIEMPO ] ;
//                 | deactivate ID ;
//                 | alert LIT_TEXTO ;
//                 | log LIT_TEXTO ;
//   condicion    -> termino { or termino }
//   termino      -> factor { and factor }
//   factor       -> not factor | ( condicion ) | true | false | comparacion
//   comparacion  -> valor OP_REL valor
//   valor        -> ID | [ - ] numero
//
// Es descenso recursivo, cada regla es un metodo con el mismo nombre y se llaman
// entre ellos. Con ver el token actual ya sabe por donde irse (LL(1)).
// Saca dos arboles, el AST (pestaña Arbol) y el de derivacion con todas las reglas
// y tokens (pestaña Derivacion), este ultimo se arma con una pila de reglas.
// Cuando hay error se anota, se brinca hasta un ; o } y sigue (modo panico)
public final class Parser {

    // 02 Atributos

    private final List<Token> tokens; // los del lexer, terminan en EOF
    private int posicion = 0;

    private final List<ErrorSintactico> errores = new ArrayList<>();
    private final List<Declaracion> declaraciones = new ArrayList<>();

    // pila para el arbol de derivacion, la ultima es la regla que se esta leyendo
    private final List<Nodo> pilaDeReglas = new ArrayList<>();

    // se lanza cuando falla una regla para salir hasta donde se recupera
    // (el error ya se anoto antes)
    private static final class ErrorDeSintaxis extends RuntimeException {
    }

    // 03 Constructor
    public Parser(List<Token> tokens) {
        this.tokens = new ArrayList<>(tokens);
        // el lexer siempre pone el EOF pero por si acaso
        if (this.tokens.isEmpty() || this.tokens.get(this.tokens.size() - 1).tipo() != TipoToken.EOF) {
            this.tokens.add(new Token(TipoToken.EOF, TipoToken.EOF.categoria(), "", 1, 1));
        }
    }

    // 04 Metodo principal
    // programa -> dome ID { declaracion* every* } EOF
    public ResultadoSintactico analizar() {
        Nodo programa = new Nodo("programa", "", tokens.get(0));

        // raiz del arbol de derivacion, nunca sale de la pila
        Nodo derivacion = new Nodo("programa", "", tokens.get(0));
        pilaDeReglas.add(derivacion);

        Nodo dome = dome();
        if (dome == null) {
            // ni la { del dome hay, ya no se revisa nada
            return new ResultadoSintactico(programa, null, errores, declaraciones);
        }
        programa.agregar(dome);

        // despues de cerrar el dome ya no puede venir nada
        if (es(TipoToken.EOF)) {
            derivacion.agregar(new Nodo("EOF", "", actual()));
        } else {
            reportar("SIN-005", "Ya se cerró el dome: no debe haber nada después, y llegó " + describir(actual()));
        }

        // si hubo errores el arbol de derivacion queda a medias, mejor no se manda
        if (!errores.isEmpty()) {
            derivacion = null;
        }
        return new ResultadoSintactico(programa, derivacion, errores, declaraciones);
    }

    // 05 dome ID { declaracion* every* }

    private Nodo dome() {
        Nodo dome = new Nodo("dome", "?", actual());

        // la cabecera, dome Nombre {
        try {
            esperar(TipoToken.PR_DOME, "'dome' al inicio del programa");
            Token nombre = esperar(TipoToken.ID, "el nombre del dome");
            dome = new Nodo("dome", nombre.lexema(), nombre);
            declaraciones.add(new Declaracion(nombre.lexema(), "domo", "", "", nombre.linea()));
            esperar(TipoToken.LLAVE_A, "'{' después del nombre del dome");
        } catch (ErrorDeSintaxis e) {
            // cabecera mal, se busca la { para revisar lo de adentro
            saltarHastaLlaveAbierta();
            if (!es(TipoToken.LLAVE_A)) {
                return null;
            }
            avanzar(); // la {
        }

        // adentro van primero las declaraciones y luego los every
        boolean yaHuboEvery = false;
        while (!es(TipoToken.LLAVE_C) && !es(TipoToken.EOF)) {
            int posicionAlEmpezar = posicion;
            try {
                if (es(TipoToken.PR_SENSOR) || es(TipoToken.PR_ACTUATOR)) {
                    if (yaHuboEvery) {
                        // se reporta pero si se sigue revisando la declaracion
                        reportar("SIN-006", "Las declaraciones de sensor y actuator van antes de los bloques every");
                    }
                    dome.agregar(declaracion());
                } else if (es(TipoToken.PR_EVERY)) {
                    yaHuboEvery = true;
                    dome.agregar(every());
                } else {
                    throw error("SIN-003", "sensor, actuator o every dentro del dome");
                }
            } catch (ErrorDeSintaxis e) {
                sincronizar(posicionAlEmpezar);
            }
        }

        cerrarBloque("el dome");
        return dome;
    }

    // 06 declaracion -> sensor tipoSensor ID LIT_UBICACION ;
    //                | actuator tipoActuador ID LIT_UBICACION ;

    private Nodo declaracion() {
        abrir("declaracion");
        Token palabra = avanzar(); // sensor o actuator
        boolean esSensor = palabra.tipo() == TipoToken.PR_SENSOR;

        if (esSensor && !esTipoDeSensor(actual().tipo())) {
            throw error("SIN-002", "un tipo de sensor (temperature, humidity, soil, light o co2)");
        }
        if (!esSensor && !esTipoDeActuador(actual().tipo())) {
            throw error("SIN-002", "un tipo de actuador (irrigation, ventilation o lighting)");
        }
        abrir(esSensor ? "tipoSensor" : "tipoActuador");
        Token tipo = avanzar();
        cerrar();

        Token nombre = esperar(TipoToken.ID, "el nombre del " + palabra.lexema());
        Token ubicacion = esperar(TipoToken.LIT_UBICACION, "la ubicación del " + palabra.lexema() + " (por ejemplo @A1)");

        // se guarda antes del ; por si lo unico que falta es el ;
        String categoria = esSensor ? "sensor" : "actuador";
        declaraciones.add(new Declaracion(nombre.lexema(), categoria, tipo.lexema(), ubicacion.lexema(), nombre.linea()));

        esperar(TipoToken.PUNTO_COMA, "';' al final de la declaración");
        cerrar();

        Nodo nodo = new Nodo(palabra.lexema(), nombre.lexema(), palabra);
        nodo.agregar(new Nodo("tipo", tipo.lexema(), tipo));
        nodo.agregar(new Nodo("ubicación", ubicacion.lexema(), ubicacion));
        return nodo;
    }

    // 07 every -> every LIT_TIEMPO bloque

    private Nodo every() {
        abrir("every");
        Token palabra = avanzar();
        Nodo nodo = new Nodo("every", "?", palabra);

        try {
            Token tiempo = esperar(TipoToken.LIT_TIEMPO, "un tiempo después de every (por ejemplo 10min)");
            nodo = new Nodo("every", tiempo.lexema(), palabra);
        } catch (ErrorDeSintaxis e) {
            // falta el tiempo, igual se revisa el bloque
            saltarHastaLlaveAbierta();
        }

        bloque(nodo);
        cerrar();
        return nodo;
    }

    // 08 bloque -> { instruccion* }
    // lo que encuentre se mete como hijo de padre

    private void bloque(Nodo padre) {
        abrir("bloque");
        esperar(TipoToken.LLAVE_A, "'{' para abrir el bloque de " + padre.tipo());

        while (!es(TipoToken.LLAVE_C) && !es(TipoToken.EOF)) {
            int posicionAlEmpezar = posicion;
            try {
                padre.agregar(instruccion());
            } catch (ErrorDeSintaxis e) {
                sincronizar(posicionAlEmpezar);
            }
        }

        cerrarBloque(padre.tipo());
        cerrar();
    }

    // 09 instruccion, con el token actual se ve cual es

    private Nodo instruccion() {
        abrir("instruccion");
        Nodo nodo;
        if (es(TipoToken.PR_IF)) {
            nodo = si();
        } else if (es(TipoToken.PR_ACTIVATE)) {
            nodo = activar();
        } else if (es(TipoToken.PR_DEACTIVATE)) {
            nodo = desactivar();
        } else if (es(TipoToken.PR_ALERT) || es(TipoToken.PR_LOG)) {
            nodo = mensaje();
        } else if (es(TipoToken.PR_ELSE)) {
            reportar("SIN-003", "Hay un 'else' sin su 'if': el else va justo después de la '}' del if");
            throw new ErrorDeSintaxis();
        } else {
            throw error("SIN-003", "una instrucción (if, activate, deactivate, alert o log)");
        }
        cerrar();
        return nodo;
    }

    // if ( condicion ) bloque [ else bloque ]
    // se llama si() porque if ya es palabra de Java
    private Nodo si() {
        Token palabraIf = avanzar();
        Nodo nodoIf = new Nodo("if", "", palabraIf);
        Nodo nodoCondicion = new Nodo("condición", "", palabraIf);

        try {
            esperar(TipoToken.PAREN_A, "'(' después de if");
            nodoCondicion.agregar(condicion());
            esperar(TipoToken.PAREN_C, "')' para cerrar la condición del if");
        } catch (ErrorDeSintaxis e) {
            // condicion mala, se brinca pero el bloque si se revisa
            saltarHastaLlaveAbierta();
        }
        nodoIf.agregar(nodoCondicion);

        Nodo entonces = new Nodo("entonces", "", actual());
        bloque(entonces);
        nodoIf.agregar(entonces);

        // el else es opcional
        if (es(TipoToken.PR_ELSE)) {
            Token palabraElse = avanzar();
            Nodo sino = new Nodo("sino", "", palabraElse);
            bloque(sino);
            nodoIf.agregar(sino);
        }
        return nodoIf;
    }

    // activate ID [ -> LIT_TIEMPO ] ;
    private Nodo activar() {
        Token palabra = avanzar();
        Token actuador = esperar(TipoToken.ID, "el nombre del actuador después de activate");
        Nodo nodo = new Nodo("activate", actuador.lexema(), palabra);

        // la duracion es opcional, solo si viene ->
        if (es(TipoToken.OP_DIR)) {
            avanzar();
            Token tiempo = esperar(TipoToken.LIT_TIEMPO, "un tiempo después de '->' (por ejemplo 5min)");
            nodo.agregar(new Nodo("duración", tiempo.lexema(), tiempo));
        }

        esperar(TipoToken.PUNTO_COMA, "';' al final de la instrucción");
        return nodo;
    }

    // deactivate ID ;
    private Nodo desactivar() {
        Token palabra = avanzar();
        Token actuador = esperar(TipoToken.ID, "el nombre del actuador después de deactivate");
        esperar(TipoToken.PUNTO_COMA, "';' al final de la instrucción");
        return new Nodo("deactivate", actuador.lexema(), palabra);
    }

    // alert LIT_TEXTO ; y log LIT_TEXTO ; (son iguales)
    private Nodo mensaje() {
        Token palabra = avanzar();
        Token texto = esperar(TipoToken.LIT_TEXTO, "un texto entre comillas después de " + palabra.lexema());
        esperar(TipoToken.PUNTO_COMA, "';' al final de la instrucción");
        return new Nodo(palabra.lexema(), texto.lexema(), palabra);
    }

    // 10 Condiciones
    // van en tres niveles por la precedencia (not, luego and, luego or)
    // a > 1 or b > 2 and c > 3  queda como  a > 1 or (b > 2 and c > 3)

    // condicion -> termino { or termino }
    private Nodo condicion() {
        abrir("condicion");
        Nodo izquierda = termino();
        while (es(TipoToken.PR_OR)) {
            Token or = avanzar();
            Nodo derecha = termino();
            Nodo nodo = new Nodo("or", "", or);
            nodo.agregar(izquierda);
            nodo.agregar(derecha);
            izquierda = nodo; // asi se agrupa a la izquierda
        }
        cerrar();
        return izquierda;
    }

    // termino -> factor { and factor }
    private Nodo termino() {
        abrir("termino");
        Nodo izquierda = factor();
        while (es(TipoToken.PR_AND)) {
            Token and = avanzar();
            Nodo derecha = factor();
            Nodo nodo = new Nodo("and", "", and);
            nodo.agregar(izquierda);
            nodo.agregar(derecha);
            izquierda = nodo;
        }
        cerrar();
        return izquierda;
    }

    // factor -> not factor | ( condicion ) | true | false | comparacion
    private Nodo factor() {
        abrir("factor");
        Nodo nodo;
        if (es(TipoToken.PR_NOT)) {
            Token not = avanzar();
            nodo = new Nodo("not", "", not);
            nodo.agregar(factor());
        } else if (es(TipoToken.PAREN_A)) {
            avanzar();
            nodo = condicion(); // en el AST no se guardan los parentesis
            esperar(TipoToken.PAREN_C, "')' para cerrar el paréntesis");
        } else if (es(TipoToken.PR_TRUE) || es(TipoToken.PR_FALSE)) {
            Token booleano = avanzar();
            nodo = new Nodo("booleano", booleano.lexema(), booleano);
        } else {
            nodo = comparacion();
        }
        cerrar();
        return nodo;
    }

    // comparacion -> valor OP_REL valor
    private Nodo comparacion() {
        abrir("comparacion");
        Nodo izquierda = valor();
        if (!es(TipoToken.OP_REL)) {
            throw error("SIN-004", "un operador de comparación (>, <, >=, <=, == o !=)");
        }
        Token operador = avanzar();
        Nodo derecha = valor();

        Nodo nodo = new Nodo("comparación", operador.lexema(), operador);
        nodo.agregar(izquierda);
        nodo.agregar(derecha);
        cerrar();
        return nodo;
    }

    // valor -> ID | [ - ] numero
    // aqui se junta el signo, el lexer manda "-" y "5C" separados (docs/08)
    private Nodo valor() {
        abrir("valor");
        if (es(TipoToken.ID)) {
            Token id = avanzar();
            cerrar();
            return new Nodo("ID", id.lexema(), id);
        }

        Token signo = null;
        if (es(TipoToken.OP_ARIT) && actual().lexema().equals("-")) {
            signo = avanzar();
        }

        if (esNumero(actual().tipo())) {
            abrir("numero");
            Token numero = avanzar();
            cerrar(); // numero
            cerrar(); // valor
            if (signo == null) {
                return new Nodo(numero.tipo().name(), numero.lexema(), numero);
            }
            return new Nodo(numero.tipo().name(), "-" + numero.lexema(), signo);
        }

        if (signo != null) {
            throw error("SIN-004", "un número después de '-'");
        }
        throw error("SIN-004", "un sensor o un número en la comparación");
    }

    // 11 Recuperacion de errores

    // modo panico, se brinca tokens hasta un ; (se lo come), una } (esa no)
    // o una palabra con la que empieza otra instruccion
    private void sincronizar(int posicionAlEmpezar) {
        // si no se avanzo nada hay que brincar uno, si no se cicla
        if (posicion == posicionAlEmpezar) {
            avanzar();
        }

        while (!es(TipoToken.EOF)) {
            if (es(TipoToken.PUNTO_COMA)) {
                avanzar();
                return;
            }
            if (es(TipoToken.LLAVE_C) || empiezaInstruccion(actual().tipo())) {
                return;
            }
            avanzar();
        }
    }

    // cuando la cabecera de dome, every o if esta mal se brinca hasta su {
    // para no perder el bloque (o hasta ; } o EOF si no hay bloque)
    private void saltarHastaLlaveAbierta() {
        while (!es(TipoToken.LLAVE_A) && !es(TipoToken.PUNTO_COMA)
                && !es(TipoToken.LLAVE_C) && !es(TipoToken.EOF)) {
            avanzar();
        }
    }

    // si falta la } se reporta, pero el bloque si se queda en el arbol
    private void cerrarBloque(String deQue) {
        if (es(TipoToken.LLAVE_C)) {
            avanzar();
        } else {
            anotarEsperado("SIN-001", "'}' para cerrar el bloque de " + deQue);
        }
    }

    // 12 Metodos de apoyo

    private Token actual() {
        return tokens.get(posicion);
    }

    private boolean es(TipoToken tipo) {
        return actual().tipo() == tipo;
    }

    // pasa al siguiente token y el actual se cuelga como hoja en la derivacion
    private Token avanzar() {
        Token token = actual();
        if (token.tipo() != TipoToken.EOF) {
            reglaActual().agregar(new Nodo(token.tipo().name(), token.lexema(), token));
            posicion++;
        }
        return token;
    }

    // 13 Arbol de derivacion
    // con errores la pila queda chueca pero da igual, ese arbol no se manda

    // mete la regla a la pila
    private void abrir(String regla) {
        Nodo nodo = new Nodo(regla, "", actual());
        reglaActual().agregar(nodo);
        pilaDeReglas.add(nodo);
    }

    // la saca
    private void cerrar() {
        pilaDeReglas.remove(pilaDeReglas.size() - 1);
    }

    private Nodo reglaActual() {
        return pilaDeReglas.get(pilaDeReglas.size() - 1);
    }

    // si viene lo que se esperaba avanza, si no SIN-001
    private Token esperar(TipoToken tipo, String queSeEsperaba) {
        if (es(tipo)) {
            return avanzar();
        }
        throw error("SIN-001", queSeEsperaba);
    }

    // arma el "se esperaba X y llego Y" y regresa la excepcion
    private ErrorDeSintaxis error(String codigo, String queSeEsperaba) {
        anotarEsperado(codigo, queSeEsperaba);
        return new ErrorDeSintaxis();
    }

    private void anotarEsperado(String codigo, String queSeEsperaba) {
        reportar(codigo, "Se esperaba " + queSeEsperaba + " y llegó " + describir(actual()));
    }

    private void reportar(String codigo, String descripcion) {
        Token token = actual();
        errores.add(new ErrorSintactico(codigo, "Error sintáctico: " + descripcion, token.linea(), token.columna()));
    }

    private String describir(Token token) {
        if (token.tipo() == TipoToken.EOF) {
            return "el fin del archivo";
        }
        return "'" + token.lexema() + "'";
    }

    private boolean esTipoDeSensor(TipoToken tipo) {
        return tipo == TipoToken.PR_TEMPERATURE || tipo == TipoToken.PR_HUMIDITY
                || tipo == TipoToken.PR_SOIL || tipo == TipoToken.PR_LIGHT || tipo == TipoToken.PR_CO2;
    }

    private boolean esTipoDeActuador(TipoToken tipo) {
        return tipo == TipoToken.PR_IRRIGATION || tipo == TipoToken.PR_VENTILATION
                || tipo == TipoToken.PR_LIGHTING;
    }

    // el tiempo no cuenta aqui, ese solo va en every y en ->
    private boolean esNumero(TipoToken tipo) {
        return tipo == TipoToken.LIT_ENTERO || tipo == TipoToken.LIT_REAL
                || tipo == TipoToken.LIT_TEMP || tipo == TipoToken.LIT_HUMEDAD
                || tipo == TipoToken.LIT_LUZ || tipo == TipoToken.LIT_CO2;
    }

    // para el modo panico
    private boolean empiezaInstruccion(TipoToken tipo) {
        return tipo == TipoToken.PR_SENSOR || tipo == TipoToken.PR_ACTUATOR || tipo == TipoToken.PR_EVERY
                || tipo == TipoToken.PR_IF || tipo == TipoToken.PR_ACTIVATE || tipo == TipoToken.PR_DEACTIVATE
                || tipo == TipoToken.PR_ALERT || tipo == TipoToken.PR_LOG;
    }
}
