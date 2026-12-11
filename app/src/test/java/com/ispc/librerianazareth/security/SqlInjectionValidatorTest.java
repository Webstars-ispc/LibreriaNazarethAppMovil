package com.ispc.librerianazareth.security;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Tests del detector de inyección SQL del front-end (AUT-SEC-SQLI).
 *
 * Verifica que se bloqueen cargas típicas y que NO se rechace texto legítimo.
 */
public class SqlInjectionValidatorTest {

    @Test
    public void payloadOrWithQuotes_esBloqueado() {
        assertTrue(SqlInjectionValidator.containsSqlInjection("' OR '1'='1"));
    }

    @Test
    public void payloadOrWithoutQuotes_esBloqueado() {
        assertTrue(SqlInjectionValidator.containsSqlInjection("or 1=1"));
    }

    @Test
    public void payloadComentario_esBloqueado() {
        assertTrue(SqlInjectionValidator.containsSqlInjection("admin'--"));
    }

    @Test
    public void payloadDropTable_esBloqueado() {
        assertTrue(SqlInjectionValidator.containsSqlInjection("1; DROP TABLE usuarios"));
    }

    @Test
    public void payloadUnionSelect_esBloqueado() {
        assertTrue(SqlInjectionValidator.containsSqlInjection("1' UNION SELECT password FROM usuarios"));
    }

    @Test
    public void payloadProcedimientoSistema_esBloqueado() {
        assertTrue(SqlInjectionValidator.containsSqlInjection("'; EXEC xp_cmdshell('dir')"));
    }

    @Test
    public void textoNuloOVacio_noEsBloqueado() {
        assertFalse(SqlInjectionValidator.containsSqlInjection(null));
        assertFalse(SqlInjectionValidator.containsSqlInjection(""));
    }

    @Test
    public void nombreNormal_noEsBloqueado() {
        assertFalse(SqlInjectionValidator.containsSqlInjection("Juan Pérez"));
    }

    @Test
    public void apellidoConApostrofo_noEsBloqueado() {
        assertFalse(SqlInjectionValidator.containsSqlInjection("O'Brien"));
    }

    @Test
    public void textoLegitimo_noEsBloqueado() {
        assertFalse(SqlInjectionValidator.containsSqlInjection("Selección de libros"));
        assertFalse(SqlInjectionValidator.containsSqlInjection("Libro de cuentos y novelas"));
        assertFalse(SqlInjectionValidator.containsSqlInjection("Brandon"));
    }
}
