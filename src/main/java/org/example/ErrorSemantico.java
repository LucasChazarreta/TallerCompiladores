package org.example;

import org.antlr.v4.runtime.Token;

/**
 * Representa un error semántico con ubicación (línea/columna) y mensaje.
 * Útil para acumular errores y mostrarlos al finalizar el análisis.
 */
public class ErrorSemantico {

    private final String mensaje;
    private final int linea;
    private final int columna;

    public ErrorSemantico(String mensaje, int linea, int columna) {
        this.mensaje = mensaje;
        this.linea = linea;
        this.columna = columna;
    }

    public static ErrorSemantico desdeToken(String mensaje, Token tk) {
        int lin = (tk != null) ? tk.getLine() : -1;
        int col = (tk != null) ? tk.getCharPositionInLine() : -1;
        return new ErrorSemantico(mensaje, lin, col);
    }

    public String getMensaje() {
        return mensaje;
    }

    public int getLinea() {
        return linea;
    }

    public int getColumna() {
        return columna;
    }

    @Override
    public String toString() {
        String ubic = (linea >= 0 && columna >= 0) ? ("L" + linea + ":C" + columna) : "sin-ubicación";
        return "[Error semántico] " + ubic + " -> " + mensaje;
    }
}

/**
 * Excepción semántica opcional para cortar la ejecución cuando el error es fatal.
 * En muchos flujos preferirás acumular instancias de ErrorSemantico y seguir,
 * pero esta clase es útil cuando necesitás abortar inmediatamente (por ejemplo,
 * tipos irrecuperables).
 */
class ErrorSemanticoException extends RuntimeException {
    private final Token token;

    public ErrorSemanticoException(String mensaje, Token token) {
        super(mensaje);
        this.token = token;
    }

    public Token getToken() {
        return token;
    }
}
