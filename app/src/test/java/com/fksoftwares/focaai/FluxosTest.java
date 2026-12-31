package com.fksoftwares.focaai;

import com.fksoftwares.focaai.domain.*;
import com.fksoftwares.focaai.application.*;
import java.time.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class FluxosTest {
    LocalDate dia=LocalDate.parse("2026-01-01");
    Item tarefa(String tipo) {
        return new Item("Teste",tipo,dia.toString(),"10:30",30,Recorrencia.DIARIA,10,5,"A","Abrir\nSalvar",true);
    }
    @Test public void rotinaIsolaEtapasEHistorico() {
        var r=tarefa("Rotina");
        r.alternarEtapa(dia,0);
        assertEquals("Salvar",r.proximo(dia));
        assertEquals("Abrir",r.proximo(dia.plusDays(1)));
        r.alternar(dia);
        assertFalse(r.pendente(dia));
        assertTrue(r.pendente(dia.plusDays(1)));
        assertEquals(LocalTime.of(10,15),r.limite(dia).toLocalTime());
    }
    @Test public void prazoECompromissoNaoSaoMovidos() {
        var a=new Agenda();
        var e=tarefa("Evento");
        a.adicionar(e);
        assertThrows(IllegalStateException.class,()->a.mover(e.id(),dia.plusDays(1)));
        assertEquals(15,a.livres(dia.atTime(10,0)));
    }
    @Test public void respostasAusentesNaoSaoFracassos() {
        assertEquals("Sem dados",Resumo.utilidade(List.of("Pular","Mudei de objetivo")));
        assertEquals("1 de 2",Resumo.utilidade(List.of("Sim","Pular","Em parte")));
    }
    @Test public void duplicidadeEOrcamento() {
        var a=new Agenda();
        a.sair(10000,3000,1000,"");
        a.gastar("id",4000);
        a.gastar("id",4000);
        assertEquals(3000,a.saida().livre());
        assertThrows(IllegalArgumentException.class,()->a.gastar("outro",-1));
    }
    @Test public void alertasRespeitamAntecedenciaConclusaoESilencio(){
        var c=new Caderno();
        var e=tarefa("Evento");c.agenda().adicionar(e);
        var agora=dia.atTime(10,0);
        var a=Alertas.proximos(c,agora);
        assertTrue(a.stream().anyMatch(x->x.quando().equals(dia.atTime(10,15))));
        e.alternar(dia);
        assertFalse(Alertas.proximos(c,agora).stream().anyMatch(x->x.quando().toLocalDate().equals(dia)&&x.id().equals(e.id())));
    }
    @Test public void focoCanceladoNaoEntraNoHistorico(){
        var c=new Caderno();
        c.iniciar("A","","","Livre",1000,0);
        assertThrows(IllegalStateException.class,()->c.iniciar("B","","","Livre",2000,0));
        c.encerrar(2500,false);
        assertTrue(c.registros().isEmpty());
    }
    @Test public void relatorioSeparaNotasPrivadasEIntervalos(){
        var c=new Caderno();c.anotar("Foco","privado",600);c.anotar("Intervalo","",300);
        c.anotar("Diário","reservado",420);
        var r=Panorama.gerar(c,LocalDate.now(),7);
        assertEquals(600,r.segundos());
        assertFalse(r.texto().contains("reservado"));
        assertFalse(r.texto().contains("privado"));
    }
    @Test public void orientacoesUnicas(){
        assertEquals(120,new HashSet<>(Dicas.todas()).size());
    }
}
