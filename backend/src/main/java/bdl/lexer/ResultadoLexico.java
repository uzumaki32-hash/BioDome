package bdl.lexer;

import java.util.List;

// 01 Definicion del record
// lo que regresa el lexico, asi tal cual se manda en el JSON
public record ResultadoLexico(
        List<Token> tokens,
        List<ErrorLexico> errores,
        List<Simbolo> simbolos
) {}
