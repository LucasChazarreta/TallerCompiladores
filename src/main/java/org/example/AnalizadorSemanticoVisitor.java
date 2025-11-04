package org.example;

import java.util.List;

/**
 * Pasada SEMÁNTICA compatible con la gramática actual (sin labels).
 * Verifica:
 *  - redeclaración
 *  - uso antes de declarar
 *  - compatibilidad de tipos en asignaciones y expresiones
 *
 * Tipos soportados: INT, FLOAT, STRING (text), BOOL
 * Promoción permitida: INT -> FLOAT
 */
public class AnalizadorSemanticoVisitor extends LanguageBaseVisitor<String> {

    private final TablaSimbolos tabla = new TablaSimbolos();

    public List<ErrorSemantico> getErrores() { return tabla.getErrores(); }
    public boolean hayErrores() { return tabla.hayErrores(); }

    // =========================================================
    // DECLARACIONES
    // =========================================================

    @Override
    public String visitDeclaracion(Language.DeclaracionContext ctx) {
        // caso 1: tipo listaVariables SEMI
        if (ctx.tipo() != null && ctx.listaVariables() != null) {
            Simbolo.Tipo tipo = toTipo(ctx.tipo());
            boolean esConst = false;
            for (var iv : ctx.listaVariables().inicializacionVariable()) {
                String nombre = iv.ID().getText();
                int lin = iv.ID().getSymbol().getLine();
                int col = iv.ID().getSymbol().getCharPositionInLine();

                if (!tabla.declarar(nombre, tipo, esConst, lin, col)) {
                    // ya registró error si estaba declarada en el ámbito
                    continue;
                }

                if (iv.expresion() != null) {
                    String tExpr = visit(iv.expresion());
                    if (!tiposCompatibles(tipo, tExpr)) {
                        tabla.registrarError(
                                "Asignación incompatible: no se puede asignar " + tExpr +
                                        " a variable '" + nombre + "' de tipo " + tipo, lin, col);
                    }
                }
            }
            return null;
        }

        // caso 2: CONST_KW tipo listaConstantes SEMI
        if (ctx.CONST_KW() != null && ctx.tipo() != null && ctx.listaConstantes() != null) {
            Simbolo.Tipo tipo = toTipo(ctx.tipo());
            boolean esConst = true;
            for (var cwi : ctx.listaConstantes().inicializacionConstante()) {
                String nombre = cwi.ID().getText();
                int lin = cwi.ID().getSymbol().getLine();
                int col = cwi.ID().getSymbol().getCharPositionInLine();

                if (!tabla.declarar(nombre, tipo, esConst, lin, col)) continue;

                String tExpr = visit(cwi.expresion());
                if (!tiposCompatibles(tipo, tExpr)) {
                    tabla.registrarError(
                            "Asignación incompatible: no se puede asignar " + tExpr +
                                    " a constante '" + nombre + "' de tipo " + tipo, lin, col);
                }
            }
            return null;
        }

        return null;
    }

    // =========================================================
    // ASIGNACIONES
    // =========================================================

    @Override
    public String visitInstruccionAsignacion(Language.InstruccionAsignacionContext ctx) {
        return visit(ctx.asignacion());
    }

    @Override
    public String visitAsignacion(Language.AsignacionContext ctx) {
        String nombre = ctx.ID().getText();
        int lin = ctx.ID().getSymbol().getLine();
        int col = ctx.ID().getSymbol().getCharPositionInLine();

        Simbolo s = tabla.buscar(nombre);
        if (s == null) {
            tabla.registrarError("Variable no declarada: " + nombre, lin, col);
            return null;
        }

        String tExpr = visit(ctx.expresion());
        if (!tiposCompatibles(s.getTipoDeclarado(), tExpr)) {
            tabla.registrarError(
                    "Tipo incompatible: se esperaba " + s.getTipoDeclarado() +
                            " pero se encontró " + tExpr, lin, col);
        }
        return null;
    }

    // =========================================================
    // EXPRESIONES (inferencia de tipos)
    // =========================================================

    @Override
    public String visitExprOr(Language.ExprOrContext ctx) {
        var ands = ctx.exprAnd();
        if (ands.size() == 1) {
            return visit(ands.get(0)); // sin OR: propaga el tipo del único término
        }
        // con OR: todos deben ser BOOL
        for (var a : ands) {
            String t = visit(a);
            if (!"BOOL".equals(t)) { marcarOpBool("or", ctx); return "ERROR"; }
        }
        return "BOOL";
    }

    @Override
    public String visitExprAnd(Language.ExprAndContext ctx) {
        var rels = ctx.exprRel();
        if (rels.size() == 1) {
            return visit(rels.get(0)); // sin AND: propaga el tipo
        }
        // con AND: todos deben ser BOOL
        for (var r : rels) {
            String t = visit(r);
            if (!"BOOL".equals(t)) { marcarOpBool("and", ctx); return "ERROR"; }
        }
        return "BOOL";
    }

    @Override
    public String visitExprRel(Language.ExprRelContext ctx) {
        var adds = ctx.exprAdd();
        if (adds.size() == 1) {
            return visit(adds.get(0)); // sin operadores relacionales: propaga el tipo
        }
        // con comparaciones: resultado es BOOL y verificamos comparabilidad
        String base = visit(adds.get(0));
        for (int i = 1; i < adds.size(); i++) {
            String rhs = visit(adds.get(i));
            if (!comparables(base, rhs)) {
                marcar("Comparación inválida entre " + base + " y " + rhs, ctx);
                return "ERROR";
            }
            base = rhs; // seguir chequeando cadena
        }
        return "BOOL";
    }

    // Suma/Resta
    @Override
    public String visitExprAdd(Language.ExprAddContext ctx) {
        var muls = ctx.exprMul();
        String t = visit(muls.get(0));
        for (int i = 1; i < muls.size(); i++) {
            String u = visit(muls.get(i));
            t = tipoSumaResta(t, u, ctx);
            if ("ERROR".equals(t)) break;
        }
        return t;
    }

    // Mult/Div
    @Override
    public String visitExprMul(Language.ExprMulContext ctx) {
        var uns = ctx.exprUnary();
        String t = visit(uns.get(0));
        for (int i = 1; i < uns.size(); i++) {
            String u = visit(uns.get(i));
            t = tipoMulDiv(t, u, ctx);
            if ("ERROR".equals(t)) break;
        }
        return t;
    }

    // Unarios: +x, -x, not x
    @Override
    public String visitExprUnary(Language.ExprUnaryContext ctx) {
        if (ctx.exprUnary() != null) {
            String sub = visit(ctx.exprUnary());
            if (ctx.PLUS() != null || ctx.MINUS() != null) {
                if (!esNumerico(sub)) { marcarOpNum("+' o -' (unario)", ctx); return "ERROR"; }
                return sub; // INT o FLOAT
            }
            if (ctx.NOT_KW() != null) {
                if (!"BOOL".equals(sub)) { marcarOpBool("not", ctx); return "ERROR"; }
                return "BOOL";
            }
        }
        return visit(ctx.exprPrimary());
    }

    // Primarios: literales, ID, (expr)
    @Override
    public String visitExprPrimary(Language.ExprPrimaryContext ctx) {
        if (ctx.NUMBER() != null) {
            String txt = ctx.NUMBER().getText();
            return txt.contains(".") ? "FLOAT" : "INT";
        }
        if (ctx.STRING_LIT() != null) return "STRING";
        if (ctx.TRUE_KW() != null || ctx.FALSE_KW() != null) return "BOOL";

        if (ctx.ID() != null && ctx.LPAREN() == null) {
            String nombre = ctx.ID().getText();
            Simbolo s = tabla.buscar(nombre);
            if (s == null) {
                int lin = ctx.ID().getSymbol().getLine();
                int col = ctx.ID().getSymbol().getCharPositionInLine();
                tabla.registrarError("Uso de variable no declarada: " + nombre, lin, col);
                return "ERROR";
            }
            return s.getTipoDeclarado().toString();
        }

        if (ctx.LPAREN() != null && ctx.expresion() != null) {
            return visit(ctx.expresion());
        }

        // llamadas/fun_predefinidas aún no tipeadas -> ERROR por ahora
        return "ERROR";
    }

    // =========================================================
    // UTILIDADES
    // =========================================================

    private Simbolo.Tipo toTipo(Language.TipoContext ctx) {
        if (ctx.INT_KW() != null)   return Simbolo.Tipo.INT;
        if (ctx.FLOAT_KW() != null) return Simbolo.Tipo.FLOAT;
        if (ctx.STRING_KW() != null)return Simbolo.Tipo.STRING;
        if (ctx.BOOL_KW() != null)  return Simbolo.Tipo.BOOL;
        throw new RuntimeException("Tipo desconocido en la declaración.");
    }

    private boolean esNumerico(String t) { return "INT".equals(t) || "FLOAT".equals(t); }

    private boolean comparables(String a, String b) {
        if (esNumerico(a) && esNumerico(b)) return true;
        if ("STRING".equals(a) && "STRING".equals(b)) return true; // para == / !=
        if ("BOOL".equals(a) && "BOOL".equals(b))     return true; // para == / !=
        return false;
    }

    private String tipoSumaResta(String a, String b, org.antlr.v4.runtime.ParserRuleContext ctx) {
        // Si hay STRING en la suma/resta, interpretamos concatenación para '+'
        if ("STRING".equals(a) || "STRING".equals(b)) return "STRING";
        if (esNumerico(a) && esNumerico(b)) {
            return ("FLOAT".equals(a) || "FLOAT".equals(b)) ? "FLOAT" : "INT";
        }
        marcar("Operación aritmética inválida entre " + a + " y " + b, ctx);
        return "ERROR";
    }


    private String tipoMulDiv(String a, String b, org.antlr.v4.runtime.ParserRuleContext ctx) {
        if (esNumerico(a) && esNumerico(b)) {
            if ("FLOAT".equals(a) || "FLOAT".equals(b)) return "FLOAT";
            return "INT";
        }
        marcar("Operación aritmética inválida entre " + a + " y " + b, ctx);
        return "ERROR";
    }

    /** Exacto o promoción INT→FLOAT */
    private boolean tiposCompatibles(Simbolo.Tipo varTipo, String tipoExpr) {
        if (tipoExpr == null || "ERROR".equals(tipoExpr)) return false;
        try {
            Simbolo.Tipo tExpr = Simbolo.Tipo.valueOf(tipoExpr);
            if (varTipo == tExpr) return true;
            return (varTipo == Simbolo.Tipo.FLOAT && tExpr == Simbolo.Tipo.INT);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private void marcar(String msg, org.antlr.v4.runtime.ParserRuleContext ctx) {
        int lin = ctx.getStart().getLine(), col = ctx.getStart().getCharPositionInLine();
        tabla.registrarError(msg, lin, col);
    }
    private void marcarOpBool(String op, org.antlr.v4.runtime.ParserRuleContext ctx) {
        marcar("El operador '" + op + "' requiere booleanos.", ctx);
    }
    private void marcarOpNum(String op, org.antlr.v4.runtime.ParserRuleContext ctx) {
        marcar("El operador " + op + " requiere numéricos.", ctx);
    }
}
