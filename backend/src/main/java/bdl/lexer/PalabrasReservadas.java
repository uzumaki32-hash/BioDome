package bdl.lexer;

import java.util.ArrayList;
import java.util.List;

// 01 Definicion de la clase
// para saber si una palabra es reservada, se sacan de TipoToken
public class PalabrasReservadas {

    // 02 Metodos
    // regresa null si no es reservada, ojo que "Dome" con mayuscula no cuenta
    public static TipoToken buscar(String texto) {
        for (TipoToken tipo : TipoToken.values()) {
            if (tipo.esReservada() && tipo.palabra().equals(texto)) {
                return tipo;
            }
        }
        return null;
    }

    // la lista para el IDE
    public static List<TipoToken> todas() {
        List<TipoToken> lista = new ArrayList<>();
        for (TipoToken tipo : TipoToken.values()) {
            if (tipo.esReservada()) {
                lista.add(tipo);
            }
        }
        return lista;
    }
}
