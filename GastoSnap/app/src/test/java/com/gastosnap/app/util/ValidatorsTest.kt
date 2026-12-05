package com.gastosnap.app.util

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {

    @Test
    fun correo() {
        assertNotNull(Validators.correo(""))
        assertNotNull(Validators.correo("abc"))
        assertNotNull(Validators.correo("a@b"))
        assertNull(Validators.correo("user@mail.com"))
    }

    @Test
    fun passwordYConfirmacion() {
        assertNotNull(Validators.passwordRegistro("12345"))
        assertNull(Validators.passwordRegistro("123456"))
        assertNotNull(Validators.confirmacion("123456", "123457"))
        assertNull(Validators.confirmacion("123456", "123456"))
    }

    @Test
    fun descripcion() {
        assertNotNull(Validators.descripcion("ab"))
        assertNull(Validators.descripcion("abc"))
        assertNull(Validators.descripcion("a".repeat(50)))
        assertNotNull(Validators.descripcion("a".repeat(51)))
    }

    @Test
    fun monto() {
        assertNotNull(Validators.monto(""))
        assertNotNull(Validators.monto("0"))
        assertNotNull(Validators.monto("0.00"))
        assertNotNull(Validators.monto("abc"))
        assertNotNull(Validators.monto("10.999"))
        assertNull(Validators.monto("10.99"))
        assertNull(Validators.monto("10,5"))
        assertNull(Validators.monto("100"))
        assertEquals(10.5, Validators.parseMonto("10,5")!!, 0.0)
    }

    @Test
    fun categoria() {
        assertNotNull(Validators.categoria(null))
        assertNotNull(Validators.categoria("Otra"))
        assertNull(Validators.categoria("Transporte"))
    }

    @Test
    fun fechaNoFutura() {
        val hoy = LocalDate.of(2026, 12, 3)
        assertNotNull(Validators.fechaNoFutura(null, hoy))
        assertNotNull(Validators.fechaNoFutura(hoy.plusDays(1), hoy))
        assertNull(Validators.fechaNoFutura(hoy, hoy))
        assertNull(Validators.fechaNoFutura(hoy.minusDays(30), hoy))
    }

    @Test
    fun notaCondicional() {
        assertNotNull(Validators.nota("", "Otros"))
        assertNotNull(Validators.nota("   ", "Otros"))
        assertNull(Validators.nota("", "Transporte"))
        assertNull(Validators.nota("algo", "Otros"))
        assertNotNull(Validators.nota("a".repeat(151), "Transporte"))
        assertNull(Validators.nota("a".repeat(150), "Transporte"))
    }

    @Test
    fun fotoSegunMonto() {
        assertNull(Validators.foto(99.99, false))
        assertNotNull(Validators.foto(100.0, false))
        assertNotNull(Validators.foto(250.0, false))
        assertNull(Validators.foto(100.0, true))
        assertNull(Validators.foto(null, false))
    }

    @Test
    fun formateadores() {
        assertEquals("Q1,234.50", formatMoney(1234.5))
        assertEquals("03/12/2026", formatFecha("2026-12-03T10:00:00Z"))
        assertEquals("rara", formatFecha("rara"))
        assertEquals("http://10.0.2.2:3000/uploads/a.jpg", resolveMediaUrl("http://localhost:3000/uploads/a.jpg", "http://10.0.2.2:3000/"))
        assertEquals("http://10.0.2.2:3000/uploads/a.jpg", resolveMediaUrl("/uploads/a.jpg", "http://10.0.2.2:3000/"))
        assertEquals("https://cdn.x.com/a.jpg", resolveMediaUrl("https://cdn.x.com/a.jpg", "http://10.0.2.2:3000/"))
    }
}
