package org.example;

import java.util.*;

/**
 * Tabla de símbolos con soporte de ámbitos (pila).
 * - abrirAmbito() / cerrarAmbito() para manejar bloques
 * - declarar() para registrar identificadores en el ámbito actual
 * - buscar() para resolver por sombreado (desde el tope hacia abajo)
 * - asignar() valida tipo usando Simbolo.setValor()
 * - Acumula errores semánticos (no corta la ejecución)
 */
public class TablaSimbolos {

    private final Deque<Map<String, Simbolo>> pilaAmbitos = new ArrayDeque<>();
    private final List<ErrorSemantico> errores = new ArrayList<>();

    public TablaSimbolos() {
        // Iniciar con ámbito global
        abrirAmbito();
    }

    /** Crea un nuevo ámbito (bloque). */
    public void abrirAmbito() {
        pilaAmbitos.push(new LinkedHashMap<>());
    }

    /** Cierra el ámbito actual. Evita cerrar el global. */
    public void cerrarAmbito() {
        if (pilaAmbitos.size() <= 1) {
            // si querés, podés registrar error en lugar de ignorar
            return;
        }
        pilaAmbitos.pop();
    }

    /**
     * Declara un identificador en el ámbito actual.
     * @return true si se declaró; false si ya existía en el mismo ámbito (error acumulado).
     */
    public boolean declarar(String nombre, Simbolo.Tipo tipo, boolean constante,
                            Integer linea, Integer columna) {
        Map<String, Simbolo> actual = pilaAmbitos.peek();
        if (actual.containsKey(nombre)) {
            registrarError("Identificador ya declarado en este ámbito: " + nombre, linea, columna);
            return false;
        }
        actual.put(nombre, new Simbolo(nombre, tipo, constante));
        return true;
    }

    /**
     * Asigna un valor a un identificador ya declarado (en cualquier ámbito visible).
     * Valida compatibilidad de tipos mediante Simbolo.setValor().
     * @return true si se asignó correctamente; false si hubo error (acumulado).
     */
    public boolean asignar(String nombre, Object valor, Integer linea, Integer columna) {
        Simbolo s = buscar(nombre);
        if (s == null) {
            registrarError("Identificador no declarado: " + nombre, linea, columna);
            return false;
        }
        try {
            s.setValor(valor);
            return true;
        } catch (RuntimeException ex) {
            registrarError("Asignación inválida para '" + nombre + "': " + ex.getMessage(), linea, columna);
            return false;
        }
    }

    /** Devuelve el símbolo más cercano (desde el ámbito actual hacia el global), o null si no existe. */
    public Simbolo buscar(String nombre) {
        for (Map<String, Simbolo> ambito : pilaAmbitos) { // Deque itera desde el tope
            Simbolo s = ambito.get(nombre);
            if (s != null) return s;
        }
        return null;
    }

    /** ¿Existe un identificador en el ámbito actual (sin mirar padres)? */
    public boolean existeEnAmbitoActual(String nombre) {
        return pilaAmbitos.peek().containsKey(nombre);
    }

    /** Obtiene solo el tipo declarado de un identificador, o null si no existe. */
    public Simbolo.Tipo getTipo(String nombre) {
        Simbolo s = buscar(nombre);
        return (s != null) ? s.getTipoDeclarado() : null;
    }

    /** Agrega un error semántico a la lista interna (mantiene getErrores() solo-lectura). */
    public void registrarError(String mensaje, Integer linea, Integer columna) {
        errores.add(new ErrorSemantico(mensaje, linea, columna));
    }

    /** Devuelve una vista inmodificable de los errores acumulados. */
    public List<ErrorSemantico> getErrores() {
        return Collections.unmodifiableList(errores);
    }

    /** ¿Hubo errores semánticos acumulados? */
    public boolean hayErrores() {
        return !errores.isEmpty();
    }

    /** Borra la lista de errores (por ejemplo, entre pasadas). */
    public void limpiarErrores() {
        errores.clear();
    }

    /** Debug: devuelve un snapshot del estado. */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("TablaSimbolos{\n");
        int nivel = pilaAmbitos.size();
        for (Map<String, Simbolo> ambito : pilaAmbitos) {
            sb.append("  Ambito nivel ").append(nivel--).append(" {\n");
            for (Simbolo s : ambito.values()) {
                sb.append("    ").append(s).append("\n");
            }
            sb.append("  }\n");
        }
        sb.append("}");
        return sb.toString();
    }
}
