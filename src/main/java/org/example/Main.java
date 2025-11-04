package org.example;

import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.tree.ParseTree;

import java.nio.file.Files;
import java.nio.file.Paths;

public class Main {
    public static void main(String[] args) {
        try {
            // Ruta del programa a analizar (cambiá si querés)
            String filePath = (args.length > 0) ? args[0] : "test.lang";

            // Leer fuente
            String input = Files.readString(Paths.get(filePath));

            // Lex + Parser
            CharStream cs = CharStreams.fromString(input);
            LanguageLexer lexer = new LanguageLexer(cs);
            CommonTokenStream tokens = new CommonTokenStream(lexer);
            Language parser = new Language(tokens);

            // Regla inicial de tu gramática
            ParseTree tree = parser.programa();

            // ===== PASADA SEMÁNTICA =====
            AnalizadorSemanticoVisitor analizador = new AnalizadorSemanticoVisitor();
            analizador.visit(tree);

            if (analizador.hayErrores()) {
                System.out.println("Se encontraron errores semánticos:");
                for (ErrorSemantico err : analizador.getErrores()) {
                    System.out.println(err);
                }
                System.exit(1);
            } else {
                System.out.println("Análisis semántico exitoso.");
            }

            // ===== (OPCIONAL) EJECUCIÓN =====
            // Si ya implementaste un EjecutorVisitor, descomenta estas líneas:
            // EjecutorVisitor ejecutor = new EjecutorVisitor();
            // ejecutor.visit(tree);
            // ===== (OPCIONAL) EJECUCIÓN =====
            EjecutorVisitor ejecutor = new EjecutorVisitor();
            ejecutor.visit(tree);

        } catch (Exception e) {
            e.printStackTrace();
            System.exit(2);
        }
    }
}
