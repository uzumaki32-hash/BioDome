package bdl.parser;

import bdl.lexer.Token;

import java.util.ArrayList;
import java.util.List;

// 01 Definicion del record
// nodo del arbol, cada uno puede tener hijos adentro
// ej: programa > dome Tropical01 > sensor temp > tipo temperature, ubicacion @A1
// linea y columna son para que el IDE brinque ahi al darle clic
public record Nodo(
        String tipo,
        String valor,
        int linea,
        int columna,
        List<Nodo> hijos
) {

    // 02 Constructor
    public Nodo(String tipo, String valor, Token token) {
        this(tipo, valor, token.linea(), token.columna(), new ArrayList<>());
    }

    // 03 Metodos
    public void agregar(Nodo hijo) {
        hijos.add(hijo);
    }
}
