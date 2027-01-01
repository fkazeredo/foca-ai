package com.fksoftwares.focaai.domain.item;

import static org.junit.Assert.*;

import com.fksoftwares.focaai.Leitura;
import com.fksoftwares.focaai.domain.shared.*;
import java.time.*;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import org.junit.Test;

public class ConversaServiceTest {
  private static final LocalDate DIA = LocalDate.of(2027, 1, 4);
  private static final LocalDateTime AGORA = DIA.atTime(17, 5);
  private final ConversaService conversas = new ConversaService(Leitura.vocabulario());

  private Item item(TipoDeItem tipo, String titulo) {
    return Item.novo(
        PlanoDeItem.de(tipo, new Titulo(titulo))
            .quando(
                Quando.em(DIA, LocalTime.of(17, 5))
                    .repetindo(
                        tipo == TipoDeItem.HABITO ? Recorrencia.diaria() : Recorrencia.nenhuma()))
            .com(Detalhes.nenhum().durando(tipo.temHoraDeParar() ? 60 : 0)));
  }

  /** Qualquer caminho precisa terminar em uma ação, sem pergunta vazia. */
  @Test
  public void todoCaminhoLevaAUmaResposta() {
    for (var tipo : TipoDeItem.values()) {
      if (tipo.ficaGuardado()) continue;
      var item = item(tipo, "Assunto");
      var vistos = EnumSet.noneOf(Passo.class);
      var fila = new java.util.ArrayDeque<>(item.chamadas(DIA, Ritmo.padrao()).stream().map(Chamada::passo).toList());
      while (!fila.isEmpty()) {
        var passo = fila.poll();
        if (!vistos.add(passo)) continue;
        var conversa = conversas.sobre(item, DIA, passo, AGORA, Ritmo.padrao());
        assertFalse(tipo + " " + passo, conversa.respostas().isEmpty());
        assertTrue(conversa.respostas().size() <= 4);
        conversa.respostas().forEach(resposta -> resposta.proximo().ifPresent(fila::add));
      }
    }
  }

  /** O que aparece fora do app não pode falar de dificuldade nem de saúde. */
  @Test
  public void osTextosSaoDiscretos() {
    var proibidas = List.of("remédio", "dose", "tomou", "travad", "impuls", "esquec", "foco ruim");
    for (var tipo : TipoDeItem.values())
      for (var passo : Passo.values()) {
        if (tipo.ficaGuardado()) continue;
        var conversa = conversas.sobre(item(tipo, "Assunto"), DIA, passo, AGORA, Ritmo.padrao());
        var tudo = new StringBuilder(Leitura.ler(conversa.titulo())).append(Leitura.ler(conversa.apoio()));
        conversa.respostas().forEach(resposta -> tudo.append(Leitura.ler(resposta.rotulo())));
        var texto = tudo.toString().toLowerCase(Locale.ROOT);
        for (var palavra : proibidas) assertFalse(texto, texto.contains(palavra));
      }
  }

  @Test
  public void ligarParaAlguemSugereAPrimeiraFrase() {
    var conversa =
        conversas.sobre(
            item(TipoDeItem.LEMBRETE, "Ligar pro Caio e dar os parabéns"),
            DIA,
            Passo.AJUDA_COMECO,
            AGORA,
            Ritmo.padrao());
    assertTrue(Leitura.ler(conversa.apoio()).contains("Oi, Caio."));
  }

  @Test
  public void quemJaAdiouEncontraAjudaNoLugarDeOutroAdiamento() {
    var item = item(TipoDeItem.LEMBRETE, "Avisar");
    assertEquals(Passo.QUANDO, agoraNao(item));
    item.adiar(DIA, DIA.atTime(19, 0), AGORA);
    assertEquals(Passo.O_QUE_PEGOU, agoraNao(item));
  }

  private Passo agoraNao(Item item) {
    return conversas.sobre(item, DIA, Passo.ABERTURA, AGORA, Ritmo.padrao()).respostas().stream()
        .filter(resposta -> Leitura.ler(resposta.rotulo()).equals("Agora não"))
        .findFirst()
        .flatMap(Resposta::proximo)
        .orElseThrow();
  }

  @Test
  public void remedioNuncaOfereceVersaoMenorNemRepetir() {
    var item = item(TipoDeItem.REMEDIO, "Vitamina");
    for (var passo : List.of(Passo.ABERTURA, Passo.PERGUNTA, Passo.INSISTENCIA))
      for (var resposta : conversas.sobre(item, DIA, passo, AGORA, Ritmo.padrao()).respostas())
        assertNotEquals(Passo.O_QUE_PEGOU, resposta.proximo().orElse(null));
  }
}
