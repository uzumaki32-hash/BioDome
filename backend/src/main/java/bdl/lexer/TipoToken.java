package bdl.lexer;

// 01 Definicion del enum
// todos los tipos de token de BioDome
// las reservadas llevan como se escriben y su descripcion, las demas llevan null
// porque no tienen texto fijo. Para agregar una reservada nomas se pone aqui
public enum TipoToken {

    // Estructura
    PR_DOME("dome", "Declara un ecosistema artificial."),
    PR_SENSOR("sensor", "Declara un sensor."),
    PR_ACTUATOR("actuator", "Declara un actuador."),

    // Tipos de sensor
    PR_TEMPERATURE("temperature", "Tipo de sensor de temperatura."),
    PR_HUMIDITY("humidity", "Tipo de sensor de humedad ambiental."),
    PR_SOIL("soil", "Tipo de sensor de humedad del suelo."),
    PR_LIGHT("light", "Tipo de sensor de iluminación."),
    PR_CO2("co2", "Tipo de sensor de CO2."),

    // Tipos de actuador
    PR_IRRIGATION("irrigation", "Tipo de actuador de riego."),
    PR_VENTILATION("ventilation", "Tipo de actuador de ventilación."),
    PR_LIGHTING("lighting", "Tipo de actuador de iluminación."),

    // Acciones
    PR_ACTIVATE("activate", "Enciende un actuador."),
    PR_DEACTIVATE("deactivate", "Apaga un actuador."),
    PR_ALERT("alert", "Genera una alerta."),
    PR_LOG("log", "Registra un evento."),

    // Control
    PR_EVERY("every", "Define un intervalo de monitoreo."),
    PR_IF("if", "Inicia una condición."),
    PR_ELSE("else", "Rama alternativa."),

    // Logicos y booleanos
    PR_AND("and", "Conjunción lógica."),
    PR_OR("or", "Disyunción lógica."),
    PR_NOT("not", "Negación lógica."),
    PR_TRUE("true", "Literal booleano verdadero."),
    PR_FALSE("false", "Literal booleano falso."),

    // de aqui para abajo ya no son reservadas
    ID(null, "Identificador definido por el usuario."),

    // Literales
    LIT_ENTERO(null, "Número entero: 25"),
    LIT_REAL(null, "Número con decimales: 25.5"),
    LIT_TEMP(null, "Temperatura en grados Celsius: 30C, 25.5C"),
    LIT_HUMEDAD(null, "Porcentaje de humedad: 40%, 80.5%"),
    LIT_TIEMPO(null, "Duración: 500ms, 5s, 10min, 2h"),
    LIT_LUZ(null, "Intensidad luminosa en lux: 500lx"),
    LIT_CO2(null, "Concentración de CO2 en ppm: 800ppm"),
    LIT_UBICACION(null, "Posición física: @A1"),
    LIT_TEXTO(null, "Texto entre comillas: \"Alerta\""),

    // Operadores
    OP_REL(null, "Operador relacional: < > <= >= == !="),
    OP_ASIG(null, "Asignación: ="),
    OP_DIR(null, "Duración de una acción: ->"),
    OP_ARIT(null, "Operador aritmético: + - * /"),

    // Delimitadores
    LLAVE_A(null, "Abre bloque: {"),
    LLAVE_C(null, "Cierra bloque: }"),
    PAREN_A(null, "Abre paréntesis: ("),
    PAREN_C(null, "Cierra paréntesis: )"),
    PUNTO_COMA(null, "Fin de instrucción: ;"),
    COMA(null, "Separador: ,"),

    EOF(null, "Fin de archivo.");

    // 02 Atributos de cada valor

    private final String palabra; // null si no es reservada
    private final String descripcion;

    // 03 Constructor
    TipoToken(String palabra, String descripcion) {
        this.palabra = palabra;
        this.descripcion = descripcion;
    }

    // 04 Metodos
    public String palabra() {
        return palabra;
    }

    public String descripcion() {
        return descripcion;
    }

    public boolean esReservada() {
        return palabra != null;
    }

    // la categoria la usa el IDE para los colores, sale del nombre del token
    public String categoria() {
        if (esReservada()) {
            return "PALABRA_RESERVADA";
        }
        if (this == ID) {
            return "IDENTIFICADOR";
        }
        if (this == EOF) {
            return "FIN";
        }
        if (name().startsWith("LIT_")) {
            return "LITERAL";
        }
        if (name().startsWith("OP_")) {
            return "OPERADOR";
        }
        return "DELIMITADOR";
    }
}
