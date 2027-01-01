package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.rotina.Rotina;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface GerenciarRotinasPort {
  List<Rotina> listar();

  Optional<Rotina> buscar(Id id);

  /** Grava a rotina e tudo o que está nela. Sem identificador, cria uma nova. */
  Id salvar(Id id, Titulo nome, Recorrencia dias, List<ItemDaRotina> itens);

  /** Liga ou desliga a rotina em um dia só. */
  void ligarEm(Id id, LocalDate dia, boolean ligada);

  /** Leva junto o que está nela. O histórico fica. */
  /** Leva junto todos os itens, de todos os dias. Devolve como desfazer. */
  Runnable excluir(Id id);

  /** Deixa de valer deste dia em diante, e o que passou fica. Devolve como desfazer. */
  Runnable encerrar(Id id, LocalDate dia);
}
