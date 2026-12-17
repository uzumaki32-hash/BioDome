package bdl.api;

import bdl.lexer.Lexer;
import bdl.lexer.PalabrasReservadas;
import bdl.lexer.ResultadoLexico;
import bdl.lexer.TipoToken;
import bdl.parser.Parser;
import bdl.parser.ResultadoSintactico;
import io.javalin.Javalin;

import java.util.ArrayList;
import java.util.List;

// Servidor para que el frontend pueda usar el compilador (el navegador no corre Java)
// rutas: /api/lex, /api/analizar y /api/reservadas
// se arranca con mvn compile exec:java dentro de backend, queda en el puerto 7070
public final class Servidor {

    public static final int PUERTO = 7070;

    // el JSON que llega del front, Javalin lo convierte solo
    record PeticionAnalisis(String codigo) {}

    // respuesta de /api/analizar
    record ResultadoAnalisis(ResultadoLexico lexico, ResultadoSintactico sintactico) {}

    record PalabraReservada(String palabra, String token, String descripcion) {}

    public static void main(String[] args) {
        Javalin app = Javalin.create();

        // 01 Ruta POST /api/lex
        app.post("/api/lex", ctx -> {
            PeticionAnalisis peticion = ctx.bodyAsClass(PeticionAnalisis.class);

            ResultadoLexico resultado = new Lexer(peticion.codigo()).analizar();

            ctx.json(resultado);
        });

        // 02 Ruta POST /api/analizar
        app.post("/api/analizar", ctx -> {
            PeticionAnalisis peticion = ctx.bodyAsClass(PeticionAnalisis.class);

            // primero el lexico y con esos tokens el sintactico
            ResultadoLexico lexico = new Lexer(peticion.codigo()).analizar();

            ResultadoSintactico sintactico = new Parser(lexico.tokens()).analizar();

            ctx.json(new ResultadoAnalisis(lexico, sintactico));
        });

        // 03 Ruta GET /api/reservadas
        app.get("/api/reservadas", ctx -> {
            List<PalabraReservada> lista = new ArrayList<>();
            for (TipoToken tipo : PalabrasReservadas.todas()) {
                lista.add(new PalabraReservada(tipo.palabra(), tipo.name(), tipo.descripcion()));
            }
            ctx.json(lista);
        });

        app.start(PUERTO);
    }
}
