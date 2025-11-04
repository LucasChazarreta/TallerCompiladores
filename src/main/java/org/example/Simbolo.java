package org.example;

/**
 * Simbolo básico para tabla de símbolos:
 * - nombre del identificador
 * - tipo declarado (INT, FLOAT, STRING, BOOL)
 * - si es constante o variable
 * - valor actual (puede ser null = no inicializado)
 * <p>
 * Pensado para integrarse con un AnalizadorSemantico y un Ejecutor más adelante.
 */
public class Simbolo {

    public enum Tipo {INT, FLOAT, STRING, BOOL}

    private final String nombre;
    private final Tipo tipoDeclarado;
    private final boolean constante;
    private Object valor; // null = no inicializado

    public Simbolo(String nombre, Tipo tipoDeclarado, boolean constante) {
        this.nombre = nombre;
        this.tipoDeclarado = tipoDeclarado;
        this.constante = constante;
        this.valor = null;
    }

    public String getNombre() {
        return nombre;
    }

    public Tipo getTipoDeclarado() {
        return tipoDeclarado;
    }

    public boolean esConstante() {
        return constante;
    }

    public Object getValor() {
        return valor;
    }

    /**
     * Asigna un valor verificando:
     * - si es constante: no permitir reasignación si ya tenía valor
     * - compatibilidad de tipos (con promoción INT→FLOAT)
     */
    public void setValor(Object nuevo) {
        if (constante && this.valor != null) {
            throw new RuntimeException("No se puede reasignar una constante: " + nombre);
        }
        // null explícito -> dejar sin inicializar (si tu semántica lo permite)
        if (nuevo == null) {
            this.valor = null;
            return;
        }

        Object adaptado = adaptarATipoDeclarado(nuevo, tipoDeclarado);
        this.valor = adaptado;
    }

    /**
     * Verifica compatibilidad y realiza adaptaciones básicas:
     * - INT asignable a INT
     * - FLOAT asignable a FLOAT
     * - INT → FLOAT (promoción)
     * - STRING ↔ STRING (text)
     * - BOOL ↔ BOOL
     * <p>
     * Si necesitás otras conversiones (por ej. INT→STRING), agrégalas aquí de forma explícita.
     */
    private static Object adaptarATipoDeclarado(Object v, Tipo objetivo) {
        // Mapeo simple por clase (wrapper) esperada
        switch (objetivo) {
            case INT -> {
                if (v instanceof Integer) return v;
                if (v instanceof Double d && Math.rint(d) == d) {
                    return (int) Math.round(d);
                }
                if (v instanceof Float f && Math.rint(f) == f) {
                    return (int) Math.round(f);
                }
                // No permitimos otras conversiones implícitas (por ahora)
            }
            case FLOAT -> {
                if (v instanceof Float) return v;
                if (v instanceof Double) return ((Double) v).floatValue();
                if (v instanceof Integer) return ((Integer) v).floatValue(); // INT→FLOAT promoción
            }
            case STRING -> {
                if (v instanceof String) return v;
            }
            case BOOL -> {
                if (v instanceof Boolean) return v;
            }
        }
        throw new RuntimeException("Tipo incompatible: se esperaba " + objetivo + " y se recibió " + tipoDeRuntime(v));
    }

    private static String tipoDeRuntime(Object v) {
        if (v == null) return "null";
        if (v instanceof Integer) return "INT";
        if (v instanceof Float || v instanceof Double) return "FLOAT";
        if (v instanceof String) return "STRING";
        if (v instanceof Boolean) return "BOOL";
        return v.getClass().getSimpleName();
    }

    @Override
    public String toString() {
        String vStr = (valor == null) ? "null" : valor + " (" + tipoDeRuntime(valor) + ")";
        return "Simbolo{" +
                "nombre='" + nombre + '\'' +
                ", tipo=" + tipoDeclarado +
                ", constante=" + constante +
                ", valor=" + vStr +
                '}';
    }
}
