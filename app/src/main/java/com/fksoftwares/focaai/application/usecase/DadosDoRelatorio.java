package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.domain.decisao.Decisao;
import com.fksoftwares.focaai.domain.diario.Observacao;
import com.fksoftwares.focaai.domain.diario.RegistroDoDia;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.regra.Ocorrencia;
import com.fksoftwares.focaai.domain.relatorio.Relatorio;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Tudo de que o texto do relatório precisa, já limitado ao período. */
final class DadosDoRelatorio {
  final Relatorio atual;

  /** Do mais antigo para o atual, que é o último. */
  final List<Relatorio> evolucao;

  final List<RegistroDoDia> diario;
  final List<Observacao> observacoes;
  final List<Ocorrencia> ocorrencias;

  /** As compras feitas no período em que a pessoa já disse se valeram a pena. */
  final List<Decisao> compras;

  final List<Item> itens;

  /** O primeiro dia com o plano gravado. */
  final Optional<LocalDate> desde;

  DadosDoRelatorio(
      List<Relatorio> evolucao,
      List<RegistroDoDia> diario,
      List<Observacao> observacoes,
      List<Ocorrencia> ocorrencias,
      List<Decisao> compras,
      List<Item> itens,
      Optional<LocalDate> desde) {
    this.atual = evolucao.get(evolucao.size() - 1);
    this.evolucao = evolucao;
    this.diario = diario;
    this.observacoes = observacoes;
    this.ocorrencias = ocorrencias;
    this.compras = compras;
    this.itens = itens;
    this.desde = desde;
  }
}
