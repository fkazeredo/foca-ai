package com.fksoftwares.focaai;

import com.fksoftwares.focaai.domain.*;
import org.junit.Test;
import static org.junit.Assert.*;
import java.time.*;

public class DominioTest {
    @Test public void reservaEEstouro() {
        var s = new Saida(20000,5000,0);
        assertEquals(4000,s.gastar(11000).livre());
        assertEquals(-1000,s.gastar(16000).livre());
        assertThrows(IllegalArgumentException.class, () -> s.gastar(-1));
    }
    @Test public void pausaNaoConsomeSaldoEExpiracaoNaoSomaExtra() {
        var f = Foco.iniciar(1000,60);
        var p = f.pausar(11000);
        assertEquals(50,p.restante(91000));
        assertEquals(60,p.retomar(91000).decorrido(200000));
        assertThrows(IllegalStateException.class, () -> p.pausar(12000));
    }
    @Test public void transicaoProtegeDeslocamento() {
        assertEquals(20, Planejamento.livre(40,10,10));
        assertEquals(0, Planejamento.livre(5,10,10));
    }
    @Test public void recorrenciaNaoDerivaPorFevereiro() {
        var inicio=LocalDate.of(2026,1,31);
        assertTrue(Recorrencia.MENSAL.ocorre(inicio,LocalDate.of(2026,2,28)));
        assertFalse(Recorrencia.MENSAL.ocorre(inicio,LocalDate.of(2026,3,28)));
        assertTrue(Recorrencia.MENSAL.ocorre(inicio,LocalDate.of(2026,3,31)));
    }
}
