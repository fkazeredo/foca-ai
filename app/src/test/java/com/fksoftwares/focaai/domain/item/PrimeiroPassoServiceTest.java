package com.fksoftwares.focaai.domain.item;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.Leitura;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.util.List;
import org.junit.Test;

public class PrimeiroPassoServiceTest {
  private static final LocalDate DIA = LocalDate.of(2027, 3, 1);
  private final PrimeiroPassoService servico =
      new PrimeiroPassoService(Vocabulario.portugues());

  private static Item tarefa(String titulo, String... etapas) {
    return Item.novo(
        PlanoDeItem.de(TipoDeItem.TAREFA, new Titulo(titulo)).comEtapas(List.of(etapas)));
  }

  private String primeiro(Item item, Impedimento impedimento) {
    return Leitura.ler(servico.sugerir(item, DIA, impedimento).get(0));
  }

  @Test
  public void oPassoVemDaPropriaTarefa() {
    assertEquals(
        "Abrir a conversa com quem vai receber",
        primeiro(tarefa("Enviar o orçamento"), Impedimento.POR_ONDE_COMECAR));
    assertEquals(
        "Conferir o anexo",
        primeiro(tarefa("Enviar o orçamento", "Conferir o anexo"), Impedimento.POR_ONDE_COMECAR));
  }

  @Test
  public void cadaImpedimentoPedeUmPassoDiferente() {
    var item = tarefa("Estudar para a prova");
    assertEquals(
        "Só abrir e olhar, sem precisar resolver", primeiro(item, Impedimento.FALTA_ENERGIA));
    assertEquals("Fechar o que não é desta tarefa", primeiro(item, Impedimento.PERDI_O_FOCO));
  }

  @Test
  public void sempreHaOutroPassoESemRepetir() {
    for (var impedimento : Impedimento.values()) {
      var passos = servico.sugerir(tarefa("Assunto qualquer"), DIA, impedimento);
      assertTrue(passos.size() >= 2);
      assertEquals(passos.size(), passos.stream().distinct().count());
    }
  }

  @Test
  public void comecarPelaEtapaQueJaEraAProximaNaoCriaOutra() {
    var item = tarefa("Enviar o orçamento", "Conferir o anexo", "Enviar");
    item.comecarPor(DIA, "Conferir o anexo");
    assertEquals(2, item.etapas(DIA).todas().size());
    item.comecarPor(DIA, "Abrir a conversa");
    assertEquals("Abrir a conversa", item.etapas(DIA).proxima().orElseThrow());
  }
}
