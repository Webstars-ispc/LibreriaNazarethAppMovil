package com.ispc.librerianazareth.security;

import java.util.regex.Pattern;

/**
 * Detector de intentos de inyección SQL en entradas de texto del front-end.
 *
 * Es una clase de lógica pura (no depende del framework Android) para poder
 * testearla con JUnit en la máquina local.
 *
 * No reemplaza la protección del backend (consultas parametrizadas): solo evita
 * que el usuario envíe cargas claramente maliciosas y le da feedback inmediato.
 * Se enfoca en patrones de alta señal para no bloquear texto legítimo (por
 * ejemplo, un apellido con apóstrofo como "O'Brien" no se rechaza).
 */
public final class SqlInjectionValidator {

    private static final Pattern[] PATRONES = {
            // Comandos/consultas SQL (palabra completa, sin importar mayúsculas)
            Pattern.compile("(?i)\\b(select|insert|update|delete|drop|truncate|alter|create|union|exec|execute|declare|merge|grant|revoke)\\b"),
            // Comentarios SQL
            Pattern.compile("(--|/\\*|\\*/)"),
            // OR/AND seguido de comilla o número (' OR 1=1)
            Pattern.compile("(?i)(\\b(or|and)\\b\\s*['\"]?\\s*\\d)"),
            // Comilla seguida de OR/AND (' OR ...)
            Pattern.compile("(?i)(['\"]\\s*(or|and)\\b)"),
            // Terminación de sentencia seguida de comando (; DROP ...)
            Pattern.compile("(?i)(;\\s*(select|insert|update|delete|drop|truncate|alter|create|union|exec))"),
            // Procedimientos del sistema (xp_cmdshell, sp_executesql)
            Pattern.compile("(?i)\\b(xp_|sp_)\\w+"),
            // Funciones típicas de inyección / acceso a metadatos
            Pattern.compile("(?i)\\b(sleep|benchmark|waitfor|pg_sleep|load_file|information_schema)\\b"),
            Pattern.compile("(?i)\\binto\\s+outfile\\b"),
    };

    private SqlInjectionValidator() {
        // Clase utilitaria: no se instancia
    }

    /**
     * Indica si el texto contiene un patrón típico de inyección SQL.
     *
     * @param input texto ingresado por el usuario.
     * @return true si parece un intento de inyección SQL; false en caso contrario.
     */
    public static boolean containsSqlInjection(String input) {
        if (input == null || input.isEmpty()) {
            return false;
        }
        String texto = input.trim();
        for (Pattern patron : PATRONES) {
            if (patron.matcher(texto).find()) {
                return true;
            }
        }
        return false;
    }
}
