package org.example;

/**
 * Visitor de EJECUCIÓN (intérprete) compatible con TU gramática actual
 * (parser grammar Language; sin labels de operadores).
 *
 * Usa LanguageParser.* para los Contexts y obtiene los operadores con getChild().
 */
public class EjecutorVisitor extends LanguageBaseVisitor<Object> {

    private final TablaSimbolos tabla = new TablaSimbolos();

    public TablaSimbolos getTabla() { return tabla; }

    // =========================
    // PROGRAMA / BLOQUES
    // =========================
    @Override
    public Object visitPrograma(Language.ProgramaContext ctx) {
        return super.visitPrograma(ctx);
    }

    @Override
    public Object visitBloque(Language.BloqueContext ctx) {
        // tabla.abrirAmbito();
        Object r = super.visitBloque(ctx);
        // tabla.cerrarAmbito();
        return r;
    }

    // =========================
    // DECLARACIONES (var/const)
    // =========================
    @Override
    public Object visitDeclaracion(Language.DeclaracionContext ctx) {
        // tipo listaVariables SEMI
        if (ctx.tipo() != null && ctx.listaVariables() != null) {
            Simbolo.Tipo tipo = toTipo(ctx.tipo());
            boolean esConst = false;
            for (var iv : ctx.listaVariables().inicializacionVariable()) {
                String nombre = iv.ID().getText();
                int lin = iv.ID().getSymbol().getLine();
                int col = iv.ID().getSymbol().getCharPositionInLine();
                tabla.declarar(nombre, tipo, esConst, lin, col);
                if (iv.expresion() != null) {
                    Object valor = eval(iv.expresion());
                    tabla.asignar(nombre, valor, lin, col);
                }
            }
            return null;
        }
        // CONST_KW tipo listaConstantes SEMI
        if (ctx.CONST_KW() != null && ctx.tipo() != null && ctx.listaConstantes() != null) {
            Simbolo.Tipo tipo = toTipo(ctx.tipo());
            boolean esConst = true;
            for (var cwi : ctx.listaConstantes().inicializacionConstante()) {
                String nombre = cwi.ID().getText();
                int lin = cwi.ID().getSymbol().getLine();
                int col = cwi.ID().getSymbol().getCharPositionInLine();
                tabla.declarar(nombre, tipo, esConst, lin, col);
                Object valor = eval(cwi.expresion());
                tabla.asignar(nombre, valor, lin, col);
            }
            return null;
        }
        return null;
    }

    // =========================
    // ASIGNACIONES / PRINT / CONTROL
    // =========================
    @Override
    public Object visitInstruccionAsignacion(Language.InstruccionAsignacionContext ctx) {
        return visit(ctx.asignacion());
    }

    @Override
    public Object visitAsignacion(Language.AsignacionContext ctx) {
        String nombre = ctx.ID().getText();
        int lin = ctx.ID().getSymbol().getLine();
        int col = ctx.ID().getSymbol().getCharPositionInLine();
        Object valor = eval(ctx.expresion());
        tabla.asignar(nombre, valor, lin, col);
        return null;
    }

    @Override
    public Object visitInstruccionImpresion(Language.InstruccionImpresionContext ctx) {
        Object v = eval(ctx.expresion());
        System.out.println(stringDe(v));
        return null;
    }

    @Override
    public Object visitInstruccionCondicional(Language.InstruccionCondicionalContext ctx) {
        Object cond = eval(ctx.expresion());
        if (!(cond instanceof Boolean)) {
            int lin = ctx.getStart().getLine();
            int col = ctx.getStart().getCharPositionInLine();
            tabla.registrarError("La condición de if debe ser booleano.", lin, col);
            return null;
        }
        if ((Boolean) cond) {
            // acá va sin índice
            visit(ctx.instruccion());
        } else if (ctx.elseSiono().getChildCount() > 0) {
            // elseSiono -> ELSE_KW instruccion
            visit(ctx.elseSiono().instruccion());
        }
        return null;
    }


    @Override
    public Object visitInstruccionIterativa(Language.InstruccionIterativaContext ctx) {
        while (true) {
            Object cond = eval(ctx.expresion());
            if (!(cond instanceof Boolean)) {
                int lin = ctx.getStart().getLine();
                int col = ctx.getStart().getCharPositionInLine();
                tabla.registrarError("La condición de while debe ser booleano.", lin, col);
                break;
            }
            if (!((Boolean) cond)) break;
            visit(ctx.instruccion());
        }
        return null;
    }

    // =========================
    // EXPRESIONES
    // =========================
    private Object eval(Language.ExpresionContext ctx) { return visit(ctx); }

    @Override
    public Object visitExprOr(Language.ExprOrContext ctx) {
        java.util.List<Language.ExprAndContext> ands = ctx.exprAnd();
        Object v = visit(ands.get(0));
        if (!(v instanceof Boolean)) { marcarOpBool("or", ctx); return null; }

        boolean acc = (Boolean) v;
        for (int i = 1; i < ands.size(); i++) {
            if (acc) { visit(ands.get(i)); continue; } // cortocircuito
            Object r = visit(ands.get(i));
            if (!(r instanceof Boolean)) { marcarOpBool("or", ctx); return null; }
            acc = acc || (Boolean) r;
        }
        return acc;
    }


    @Override
    public Object visitExprAnd(Language.ExprAndContext ctx) {
        java.util.List<Language.ExprRelContext> rels = ctx.exprRel();
        Object v = visit(rels.get(0));
        if (!(v instanceof Boolean)) { marcarOpBool("and", ctx); return null; }

        boolean acc = (Boolean) v;
        for (int i = 1; i < rels.size(); i++) {
            if (!acc) { visit(rels.get(i)); continue; } // cortocircuito
            Object r = visit(rels.get(i));
            if (!(r instanceof Boolean)) { marcarOpBool("and", ctx); return null; }
            acc = acc && (Boolean) r;
        }
        return acc;
    }


    // Relacionales: == != < <= > >=
    @Override
    public Object visitExprRel(Language.ExprRelContext ctx) {
        java.util.List<Language.ExprAddContext> adds = ctx.exprAdd();
        Object base = visit(adds.get(0));
        if (adds.size() == 1) return base;

        Boolean last = Boolean.TRUE;
        for (int i = 1; i < adds.size(); i++) {
            Object rhs = visit(adds.get(i));
            String op = ctx.getChild(2 * i - 1).getText(); // operador entre ambos
            Boolean ok = comparar(base, rhs, op, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
            if (ok == null) return null;
            last = ok;
            base = rhs;
        }
        return last;
    }


    @Override
    public Object visitExprAdd(Language.ExprAddContext ctx) {
        java.util.List<Language.ExprMulContext> muls = ctx.exprMul();
        Object acc = visit(muls.get(0));
        for (int i = 1; i < muls.size(); i++) {
            Object rhs = visit(muls.get(i));
            String op = ctx.getChild(2 * i - 1).getText(); // '+' o '-'
            acc = aplicarAdd(acc, rhs, op, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
        }
        return acc;
    }

    @Override
    public Object visitExprMul(Language.ExprMulContext ctx) {
        java.util.List<Language.ExprUnaryContext> uns = ctx.exprUnary();
        Object acc = visit(uns.get(0));
        for (int i = 1; i < uns.size(); i++) {
            Object rhs = visit(uns.get(i));
            String op = ctx.getChild(2 * i - 1).getText(); // '*' o '/'
            acc = aplicarMul(acc, rhs, op, ctx.getStart().getLine(), ctx.getStart().getCharPositionInLine());
        }
        return acc;
    }

    // Unario: +x, -x, not x
    @Override
    public Object visitExprUnary(Language.ExprUnaryContext ctx) {
        if (ctx.exprUnary() != null) {
            Object v = visit(ctx.exprUnary());
            if (ctx.PLUS() != null) {
                if (!(v instanceof Number)) { marcarOpNum("+ (unario)", ctx); return null; }
                return v;
            }
            if (ctx.MINUS() != null) {
                if (v instanceof Integer i) return -i;
                if (v instanceof Double d)  return -d;
                marcarOpNum("- (unario)", ctx);
                return null;
            }
            if (ctx.NOT_KW() != null) {
                if (!(v instanceof Boolean b)) { marcarOpBool("not", ctx); return null; }
                return !b;
            }
        }
        return visit(ctx.exprPrimary());
    }

    // Primary: literales, ID, (expr), llamado/llamadaConCall/fun_predefinida
    @Override
    public Object visitExprPrimary(Language.ExprPrimaryContext ctx) {
        if (ctx.NUMBER() != null) {
            String txt = ctx.NUMBER().getText();
            if (txt.contains(".")) return Double.valueOf(txt);
            return Integer.valueOf(txt);
        }
        if (ctx.STRING_LIT() != null) {
            String s = ctx.STRING_LIT().getText();
            return s.substring(1, s.length() - 1);
        }
        if (ctx.TRUE_KW() != null)  return Boolean.TRUE;
        if (ctx.FALSE_KW() != null) return Boolean.FALSE;

        if (ctx.ID() != null && ctx.LPAREN() == null) {
            String nombre = ctx.ID().getText();
            Simbolo s = tabla.buscar(nombre);
            if (s == null) {
                int lin = ctx.ID().getSymbol().getLine();
                int col = ctx.ID().getSymbol().getCharPositionInLine();
                tabla.registrarError("Variable no declarada: " + nombre, lin, col);
            }
            return s != null ? s.getValor() : null;
        }

        if (ctx.LPAREN() != null && ctx.expresion() != null) {
            return visit(ctx.expresion());
        }

        // Placeholders (aún no implementados)
        if (ctx.llamado() != null)         return visit(ctx.llamado());
        if (ctx.llamadaConCall() != null)  return visit(ctx.llamadaConCall());
        if (ctx.fun_predefinida() != null) return visit(ctx.fun_predefinida());
        return null;
    }

    // =========================
    // UTILIDADES
    // =========================
    private Simbolo.Tipo toTipo(Language.TipoContext ctx) {
        if (ctx.INT_KW() != null)   return Simbolo.Tipo.INT;
        if (ctx.FLOAT_KW() != null) return Simbolo.Tipo.FLOAT;
        if (ctx.STRING_KW() != null)return Simbolo.Tipo.STRING;
        if (ctx.BOOL_KW() != null)  return Simbolo.Tipo.BOOL;
        throw new RuntimeException("Tipo desconocido en la declaración.");
    }

    private void marcarOpBool(String op, org.antlr.v4.runtime.ParserRuleContext ctx) {
        int lin = ctx.getStart().getLine(), col = ctx.getStart().getCharPositionInLine();
        tabla.registrarError("El operador '" + op + "' requiere booleanos.", lin, col);
    }

    private void marcarOpNum(String op, org.antlr.v4.runtime.ParserRuleContext ctx) {
        int lin = ctx.getStart().getLine(), col = ctx.getStart().getCharPositionInLine();
        tabla.registrarError("El operador " + op + " requiere numéricos.", lin, col);
    }

    private String stringDe(Object v) {
        if (v == null) return "null";
        return String.valueOf(v);
    }

    private String tipoDe(Object v) {
        if (v == null) return "null";
        if (v instanceof Integer) return "INT";
        if (v instanceof Double)  return "FLOAT";
        if (v instanceof String)  return "STRING";
        if (v instanceof Boolean) return "BOOL";
        return v.getClass().getSimpleName();
    }

    private boolean esEntero(Object n) {
        if (n instanceof Integer) return true;
        if (n instanceof Double d) return Math.rint(d) == d;
        return false;
    }

    private boolean esEntero(double d) { return Math.rint(d) == d; }

    private double toDouble(Object n) { return (n instanceof Integer i) ? i.doubleValue() : ((Double) n); }

    private Object aplicarAdd(Object a, Object b, String op, int lin, int col) {
        if (a instanceof Number && b instanceof Number) {
            double x = toDouble(a), y = toDouble(b);
            double r = op.equals("+") ? x + y : x - y;
            if (esEntero(a) && esEntero(b) && esEntero(r)) return (int) r;
            return r;
        }
        if (op.equals("+") && (a instanceof String || b instanceof String)) {
            return stringDe(a) + stringDe(b);
        }
        tabla.registrarError("Operación '" + op + "' inválida entre " + tipoDe(a) + " y " + tipoDe(b), lin, col);
        return null;
    }

    private Object aplicarMul(Object a, Object b, String op, int lin, int col) {
        if (a instanceof Number && b instanceof Number) {
            double x = toDouble(a), y = toDouble(b);
            if (op.equals("*")) {
                double r = x * y;
                if (esEntero(a) && esEntero(b) && esEntero(r)) return (int) r;
                return r;
            } else {
                if (y == 0.0) { tabla.registrarError("División por cero.", lin, col); return null; }
                return x / y;
            }
        }
        tabla.registrarError("Operación '" + op + "' inválida entre " + tipoDe(a) + " y " + tipoDe(b), lin, col);
        return null;
    }

    private Boolean comparar(Object a, Object b, String op, int lin, int col) {
        if (a instanceof Number && b instanceof Number) {
            double x = toDouble(a), y = toDouble(b);
            return switch (op) {
                case "==" -> x == y;
                case "!=" -> x != y;
                case "<"  -> x <  y;
                case "<=" -> x <= y;
                case ">"  -> x >  y;
                case ">=" -> x >= y;
                default   -> { tabla.registrarError("Operador relacional inválido: " + op, lin, col); yield null; }
            };
        }
        if (a instanceof String sa && b instanceof String sb) {
            return switch (op) {
                case "==" -> sa.equals(sb);
                case "!=" -> !sa.equals(sb);
                default   -> { tabla.registrarError("Operador '" + op + "' no válido para STRING.", lin, col); yield null; }
            };
        }
        if (a instanceof Boolean ba && b instanceof Boolean bb) {
            return switch (op) {
                case "==" -> ba.equals(bb);
                case "!=" -> !ba.equals(bb);
                default   -> { tabla.registrarError("Operador '" + op + "' no válido para BOOL.", lin, col); yield null; }
            };
        }
        tabla.registrarError("Comparación inválida entre " + tipoDe(a) + " y " + tipoDe(b), lin, col);
        return null;
    }
}
