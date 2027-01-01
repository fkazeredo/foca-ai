package com.fksoftwares.focaai.domain.item;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.Leitura;
import java.time.*;
import java.util.List;
import java.util.Optional;
import org.junit.Test;

public class InterpretacaoServiceTest {
  private static final LocalDate SEGUNDA = LocalDate.of(2027, 1, 4);

  private Interpretacao de(String texto) {
    return new InterpretacaoService(Leitura.vocabulario()).entender(texto, SEGUNDA);
  }

  @Test
  public void reconheceOTipoPelasPalavras() {
    assertEquals(TipoDeItem.LEMBRETE, de("Ligar pro Caio e dar os parabéns").tipo());
    assertEquals(TipoDeItem.CONTA, de("Pagar a luz").tipo());
    assertEquals(TipoDeItem.REMEDIO, de("Tomar vitamina 8h").tipo());
    assertEquals(TipoDeItem.LEMBRETE, de("Comprar pão").tipo());
    assertEquals(TipoDeItem.TAREFA, de("Montar a proposta").tipo());
    assertEquals(TipoDeItem.TAREFA, de("Malabarismo com aulas").tipo());
  }

  @Test
  public void tiraDiaEHoraDoTitulo() {
    var ensaio = de("Ensaio amanhã 20h");
    assertEquals("Ensaio", ensaio.titulo());
    assertEquals(Optional.of(LocalDate.of(2027, 1, 5)), ensaio.data());
    assertEquals(Optional.of(LocalTime.of(20, 0)), ensaio.hora());
    var dentista = de("Dentista sexta às 15:30");
    assertEquals("Dentista", dentista.titulo());
    assertEquals(TipoDeItem.COMPROMISSO, dentista.tipo());
    assertEquals(Optional.of(LocalDate.of(2027, 1, 8)), dentista.data());
    assertEquals(Optional.of(LocalTime.of(15, 30)), dentista.hora());
  }

  @Test
  public void comprarPodeSerReporOuUmDesejo() {
    assertEquals(Compra.DESEJO, de("Quero um pedal novo").compra());
    assertEquals("Pedal novo", de("Quero um pedal novo").produto());
    assertEquals("Cadeira", de("quero comprar uma cadeira").produto());
    assertEquals(Compra.DESEJO, de("Quero um presente de aniversário").compra());
    assertEquals(Compra.PERGUNTAR, de("Comprar um fone amanhã").compra());
    assertEquals("Fone", de("Comprar um fone amanhã").produto());
    for (var outro :
        List.of(
            "Comprar vitamina",
            "Comprar a ração",
            "Comprar ingresso do show",
            "Mercado: café e pão",
            "Ligar para a loja",
            "Comprar"))
      assertEquals(outro, outro.equals("Comprar") ? Compra.PERGUNTAR : Compra.NAO, de(outro).compra());
  }

  @Test
  public void separaOsItensDaLista() {
    var mercado = de("mercado: arroz, café e sabão");
    assertEquals("Mercado", mercado.titulo());
    assertEquals(List.of("Arroz", "Café", "Sabão"), mercado.itens());
  }

  @Test
  public void numeroQueNaoEhHoraFicaNoTitulo() {
    assertEquals("Comprar 2 pilhas", de("Comprar 2 pilhas").titulo());
    assertEquals(Optional.empty(), de("Ler 40h de conteúdo").hora());
    assertEquals("Amanhã", de("Amanhã").titulo());
  }

  private void confere(String texto, String titulo, LocalTime hora, int minutos) {
    var lido = de(texto);
    assertEquals(titulo, lido.titulo());
    assertEquals(texto, Optional.ofNullable(hora), lido.hora());
    assertEquals(texto, minutos, lido.minutos());
  }

  @Test
  public void entendeQuantoTempoDura() {
    confere("Almoço das 12h às 13h", "Almoço", LocalTime.of(12, 0), 60);
    confere("Estudar das 19:30 às 21h", "Estudar", LocalTime.of(19, 30), 90);
    confere("Show das 23h às 1h", "Show", LocalTime.of(23, 0), 120);
    confere("Academia às 18h por 1h30", "Academia", LocalTime.of(18, 0), 90);
    confere("Estudar por 40 min às 9h", "Estudar", LocalTime.of(9, 0), 40);
    confere("Ler durante 2 horas", "Ler", null, 120);
  }

  @Test
  public void academiaEAlmocoJaVemComUmaDuracao() {
    confere("Academia 18h", "Academia", LocalTime.of(18, 0), 60);
    confere("Horário de almoço 12h", "Horário de almoço", LocalTime.of(12, 0), 60);
    confere("Café da manhã às 8h", "Café da manhã", LocalTime.of(8, 0), 30);
    assertEquals(TipoDeItem.ACADEMIA, de("Ir pra academia 18h").tipo());
    assertEquals(TipoDeItem.REFEICAO, de("Horário de almoço 12h").tipo());
  }

  @Test
  public void reconheceOQueSeFazTodoDia() {
    assertEquals(TipoDeItem.ESTUDO, de("Estudar inglês 19h").tipo());
    assertEquals(TipoDeItem.CASA, de("Lavar a louça").tipo());
    assertEquals(TipoDeItem.CASA, de("Tirar o lixo 20h").tipo());
    assertEquals(TipoDeItem.HIGIENE, de("Tomar banho 7h").tipo());
    assertEquals(TipoDeItem.HIGIENE, de("Lavar o cabelo").tipo());
    assertEquals(TipoDeItem.PET, de("Passear com o cachorro 18h").tipo());
    assertEquals(TipoDeItem.PET, de("Dar comida pro gato").tipo());
    assertEquals(TipoDeItem.CUIDADO, de("Tomar água").tipo());
    assertEquals(TipoDeItem.HABITO, de("Ler antes de dormir").tipo());
    assertEquals(TipoDeItem.COMPROMISSO, de("Aula de canto 18h").tipo());
  }

  @Test
  public void quantidadeNaoEhDuracao() {
    confere("Comprar de 2 a 3 pilhas", "Comprar de 2 a 3 pilhas", null, 0);
    confere("Ligar por volta das 10h", "Ligar por volta das", LocalTime.of(10, 0), 0);
  }
}
