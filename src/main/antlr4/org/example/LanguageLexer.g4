lexer grammar LanguageLexer;

// ===== Palabras clave =====
INT_KW        : 'int';
FLOAT_KW      : 'float';
DOUBLE_KW     : 'double';
CHAR_KW       : 'char';
BOOL_KW       : 'bool';
STRING_KW     : 'string';

FUN_KW        : 'fun';
CONST_KW      : 'const';
VOID_KW       : 'void';

IF_KW         : 'if';
ELSE_KW       : 'else';
WHILE_KW      : 'while';
RETURN_KW     : 'return';
PRINT_KW      : 'print';
CALL_KW       : 'CALL';

AND_KW        : 'and';
OR_KW         : 'or';
NOT_KW        : 'not';
TRUE_KW       : 'true';
FALSE_KW      : 'false';

// Funciones predefinidas
TNORMA             : 't_norma';
TCONORMA           : 't_conorma';
PRODUCTO_KW        : 'producto';
LUKASIEWICZ_KW     : 'lukasiewicz';
PROB_SUM_KW        : 'probabilistic_sum';

// Operadores
EQ_EQ         : '==';
NOT_EQ        : '!=';
MENI          : '<=';
MAYI          : '>=';
MEN           : '<';
MAY           : '>';
ASSIGN        : '=';

PLUS          : '+';
MINUS         : '-';
STAR          : '*';
SLASH         : '/';

// Delimitadores
LPAREN        : '(';
RPAREN        : ')';
LBRACE        : '{';
RBRACE        : '}';
SEMI          : ';';
COMMA         : ',';

// Literales
NUMBER        : '-'? ( '0' | [1-9][0-9]* ) ( '.' [0-9]+ )? ;
STRING_LIT    : '"' ( ~["\\] | '\\' . )* '"' ;
CHAR_LIT      : '\'' ( ~['\\] | '\\' . ) '\'' ;

// Identificadores
ID            : [a-z] [a-zA-Z0-9_]* ;

// Espacios / comentarios
WS            : [ \t\r\n]+ -> skip ;
LINE_COMMENT  : '//' ~[\r\n]* -> skip ;
BLOCK_COMMENT : '/*' .*? '*/' -> skip ;
