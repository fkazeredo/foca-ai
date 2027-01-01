package com.fksoftwares.focaai.configuration;

import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.domain.decisao.Caminho;
import com.fksoftwares.focaai.domain.decisao.Dilema;
import com.fksoftwares.focaai.domain.decisao.EsperaDeCompra;
import com.fksoftwares.focaai.domain.decisao.Reflexao;
import com.fksoftwares.focaai.domain.foco.Alvo;
import com.fksoftwares.focaai.domain.foco.Instante;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.item.Detalhes;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import com.fksoftwares.focaai.domain.shared.Prioridade;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Texto;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Function;

/** O aplicativo de verdade, com dados de exemplo e sem tocar em nada da pessoa. */
public final class Demonstracao {
  private static final LocalTime HORA_DE_EXEMPLO = LocalTime.of(12, 40);

  private Demonstracao() {}

  /** Até onde o exemplo já andou. Cada um se monta do zero, então dá para ir e voltar. */
  public enum Momento {
    INICIO,
    ANOTADO,
    EM_FOCO,
    COM_AVISOS,
    COM_GUARDADOS
  }

  /** @param anotacao o que a pessoa teria acabado de anotar */
  public static CasosDeUso montar(
      LocalDate hoje, Momento momento, String anotacao, Idioma idioma) {
    var casos = montar(hoje, idioma);
    if (momento == Momento.INICIO) return casos;
    casos.itens.salvar(
        null, plano(TipoDeItem.LEMBRETE, anotacao)
            .quando(Quando.em(hoje, LocalTime.of(18, 5)).depoisDe(marco(casos))));
    if (momento == Momento.COM_AVISOS) comAvisos(casos, hoje, idioma);
    if (momento == Momento.COM_GUARDADOS) comGuardados(casos, idioma);
    if (momento == Momento.EM_FOCO) {
      var tarefa = casos.hoje.consultar().proximaAcao().orElseThrow().item();
      casos.foco.iniciar(
          new Titulo(tarefa.titulo()),
          Alvo.item(tarefa.id(), tarefa.dia()),
          MetodoDeFoco.INICIO_CURTO);
    }
    return casos;
  }

  public static CasosDeUso montar(LocalDate hoje, Idioma idioma) {
    Function<Frase, String> dizer = frase -> idioma.textos.ler(Texto.de(frase));
    var relogio = new RelogioParado(hoje.atTime(HORA_DE_EXEMPLO));
    var portas = PortasEmMemoria.silenciosas(relogio, idioma);
    var casos = new CasosDeUso(portas);
    casos.itens.salvar(
        null,
        plano(TipoDeItem.TAREFA, dizer.apply(Frase.DEMO_TAREFA))
            .quando(Quando.noDia(hoje))
            .com(
                Detalhes.nenhum()
                    .durando(30)
                    .com(Prioridade.ALTA)
                    .descrevendo(dizer.apply(Frase.DEMO_DESCRICAO)))
            .comEtapas(List.of(dizer.apply(Frase.DEMO_ETAPA_1), dizer.apply(Frase.DEMO_ETAPA_2))));
    casos.itens.salvar(
        null,
        plano(TipoDeItem.COMPROMISSO, dizer.apply(Frase.DEMO_COMPROMISSO))
            .quando(Quando.em(hoje, LocalTime.of(14, 0)))
            .com(Detalhes.nenhum().durando(60)));
    casos.itens.salvar(
        null,
        plano(TipoDeItem.COMPROMISSO, dizer.apply(Frase.DEMO_COMPROMISSO_FORA))
            .quando(Quando.em(hoje, LocalTime.of(19, 30)))
            .com(Detalhes.nenhum().durando(150).saindo(0, 40)));
    casos.rotinas.salvar(
        null,
        new Titulo(dizer.apply(Frase.DEMO_ROTINA)),
        Recorrencia.diaria(),
        List.of(
            new ItemDaRotina(
                null,
                plano(TipoDeItem.MARCO, dizer.apply(Frase.DEMO_MARCO))
                    .quando(Quando.em(hoje, LocalTime.of(18, 0))))));
    int[] minutosPorDia = {95, 40, 70, 55, 25, 50};
    for (int i = 0; i < minutosPorDia.length; i++)
      portas.historico.registrar(
          Registro.de(
                  TipoDeRegistro.FOCO, dizer.apply(Frase.DEMO_TAREFA), hoje.minusDays(i + 1L).atTime(10, 5))
              .durando(minutosPorDia[i] * 60L));
    portas.historico.registrar(
        Registro.de(TipoDeRegistro.FEITO, dizer.apply(Frase.DEMO_FEITO), hoje.atTime(11, 20)));
    return casos;
  }

  private static Id marco(CasosDeUso casos) {
    return casos.itens.listar().stream()
        .filter(item -> item.tipo() == TipoDeItem.MARCO)
        .findFirst()
        .orElseThrow()
        .id();
  }

  /** Um remédio para comprar e dois compromissos na mesma hora. */
  private static void comAvisos(CasosDeUso casos, LocalDate hoje, Idioma idioma) {
    casos.remedios.marcar(new Titulo(idioma.textos.ler(Texto.de(Frase.DEMO_REMEDIO))));
    casos.itens.salvar(
        null,
        plano(TipoDeItem.COMPROMISSO, idioma.textos.ler(Texto.de(Frase.DEMO_COMPROMISSO_JUNTO)))
            .quando(Quando.em(hoje, LocalTime.of(14, 30)))
            .com(Detalhes.nenhum().durando(60)));
  }

  /** O que não é de um dia, para os botões de Hoje terem o que mostrar. */
  private static void comGuardados(CasosDeUso casos, Idioma idioma) {
    Function<Frase, String> dizer = frase -> idioma.textos.ler(Texto.de(frase));
    casos.itens.salvar(
        null,
        plano(TipoDeItem.LISTA, dizer.apply(Frase.DEMO_LISTA))
            .comEtapas(
                List.of(
                    dizer.apply(Frase.DEMO_NA_LISTA_1), dizer.apply(Frase.DEMO_NA_LISTA_2))));
    casos.itens.salvar(null, plano(TipoDeItem.IDEIA, dizer.apply(Frase.DEMO_IDEIA)));
    casos.itens.salvar(null, plano(TipoDeItem.TAREFA, dizer.apply(Frase.DEMO_SEM_DATA)));
    var fone = new Titulo(dizer.apply(Frase.DEMO_DESEJO));
    casos.decisoes.esperar(
        null,
        Reflexao.sobre(new Dilema(Caminho.COMPRAR, fone, Dinheiro.ZERO, "")),
        7 * EsperaDeCompra.UM_DIA,
        null);
  }

  private static PlanoDeItem plano(TipoDeItem tipo, String titulo) {
    return PlanoDeItem.de(tipo, new Titulo(titulo));
  }

  /** No exemplo é sempre a mesma hora: nada muda enquanto a pessoa lê. */
  private static final class RelogioParado implements RelogioPort {
    private final LocalDateTime agora;

    RelogioParado(LocalDateTime agora) {
      this.agora = agora;
    }

    @Override
    public LocalDateTime agora() {
      return agora;
    }

    @Override
    public Instante instante() {
      return new Instante(agora.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(), 0);
    }
  }
}
