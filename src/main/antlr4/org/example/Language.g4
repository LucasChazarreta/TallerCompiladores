parser grammar Language;

options { tokenVocab=LanguageLexer; }


// ============ PROGRAMA ============
programa
  : ( declaracion
    | definicionFuncion
    | fun_predefinida_stmt
    | instruccion
    )* EOF
  ;

// ============ DECLARACIONES ============
declaracion
  : tipo listaVariables SEMI
  | CONST_KW tipo listaConstantes SEMI
  ;

tipo
  : INT_KW
  | FLOAT_KW
  | DOUBLE_KW
  | CHAR_KW
  | BOOL_KW
  | STRING_KW
  ;

listaVariables
  : inicializacionVariable ( COMMA inicializacionVariable )*
  ;

inicializacionVariable
  : ID
  | ID ASSIGN expresion
  ;

listaConstantes
  : inicializacionConstante ( COMMA inicializacionConstante )*
  ;

inicializacionConstante
  : ID ASSIGN expresion
  ;

// ============ FUNCIONES ============
definicionFuncion
  : FUN_KW tipoRetorno ID LPAREN parametrosOpt RPAREN bloque
  ;

tipoRetorno
  : tipo
  | VOID_KW
  ;

parametrosOpt
  : /* vacío */
  | parametros
  ;

parametros
  : parametro ( COMMA parametro )*
  ;

parametro
  : tipo ID
  ;

// ============ FUNCIONES PREDEFINIDAS ============
fun_predefinida
  : TNORMA PRODUCTO_KW     LPAREN listaArgumentosOpt RPAREN
  | TNORMA LUKASIEWICZ_KW  LPAREN listaArgumentosOpt RPAREN
  | TCONORMA PROB_SUM_KW   LPAREN listaArgumentosOpt RPAREN
  ;

fun_predefinida_stmt
  : fun_predefinida SEMI?
  ;

// ============ BLOQUES ============
bloque
  : LBRACE listainstruccion RBRACE
  ;

listainstruccion
  : /* vacío */
  | instruccion listainstruccion
  ;

instruccion
  : instruccionExpresion
  | instruccionImpresion
  | instruccionCondicional
  | instruccionIterativa
  | instruccionRetorno
  | instruccionLlamado
  | instruccionAsignacion
  | declaracion
  | bloque
  ;

instruccionAsignacion
  : asignacion SEMI?
  ;

instruccionExpresion
  : expresion SEMI?
  ;

instruccionImpresion
  : PRINT_KW LPAREN expresion RPAREN SEMI?
  ;

instruccionCondicional
  : IF_KW LPAREN expresion RPAREN instruccion elseSiono
  ;

elseSiono
  : /* vacío */
  | ELSE_KW instruccion
  ;

instruccionIterativa
  : WHILE_KW LPAREN expresion RPAREN instruccion
  ;

instruccionRetorno
  : RETURN_KW expresion SEMI
  ;

instruccionLlamado
  : CALL_KW ID LPAREN listaArgumentosOpt RPAREN SEMI?
  ;

// ============ ASIGNACIÓN ============
asignacion
  : ID ASSIGN expresion
  ;

// ============ ARGUMENTOS ============
listaArgumentosOpt
  : /* vacío */
  | listaArgumentos
  ;

listaArgumentos
  : expresion (COMMA expresion)*
  ;

// ============ EXPRESIONES (precedencia) ============
expresion
  : exprOr
  ;

exprOr
  : exprAnd (OR_KW exprAnd)*
  ;

exprAnd
  : exprRel (AND_KW exprRel)*
  ;

exprRel
  : exprAdd ( (EQ_EQ | NOT_EQ | MEN | MENI | MAY | MAYI) exprAdd )*
  ;

exprAdd
  : exprMul ( (PLUS | MINUS) exprMul )*
  ;

exprMul
  : exprUnary ( (STAR | SLASH) exprUnary )*
  ;

exprUnary
  : (PLUS | MINUS | NOT_KW) exprUnary
  | exprPrimary
  ;

exprPrimary
  : NUMBER
  | STRING_LIT
  | CHAR_LIT
  | TRUE_KW
  | FALSE_KW
  | ID
  | LPAREN expresion RPAREN
  | llamado
  | llamadaConCall
  | fun_predefinida
  ;

// --- Llamadas a funciones ---
llamado
  : ID LPAREN listaArgumentosOpt RPAREN
  ;

llamadaConCall
  : CALL_KW ID LPAREN listaArgumentosOpt RPAREN
  ;
