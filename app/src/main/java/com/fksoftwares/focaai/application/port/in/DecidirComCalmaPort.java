package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.decisao.Avaliacao;
import com.fksoftwares.focaai.domain.decisao.Parecer;
import com.fksoftwares.focaai.domain.decisao.PlanoSeVoltar;
import com.fksoftwares.focaai.domain.decisao.Reflexao;
import com.fksoftwares.focaai.domain.decisao.Regra;
import com.fksoftwares.focaai.domain.shared.Dinheiro;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Optional;

/** Pensar antes de agir. Em todas, a decisão nula é uma nova; a outra está sendo repensada. */
public interface DecidirComCalmaPort {
  /** Diz o que os fatos mostram. Não grava nada. */
  Parecer avaliar(Id decisao, Reflexao reflexao);

  void esperar(Id decisao, Reflexao reflexao, int horas, PlanoSeVoltar plano);

  void naoFazer(Id decisao, Reflexao reflexao);

  /** Grava a escolha e marca o dia de perguntar se valeu a pena. */
  void fazer(Id decisao, Reflexao reflexao, String razao);

  /** Desistir sem responder às perguntas outra vez. */
  void desistir(Id decisao);

  /**
   * Guarda se valeu a pena.
   *
   * @return o valor de uma regra que teria ajudado, quando já dá para sugerir uma
   */
  Optional<Dinheiro> responder(Id decisao, Avaliacao avaliacao);

  /** Todas, com as que pedem resposta primeiro e as mais recentes antes. */
  List<DecisaoEmPauta> decisoes();

  Optional<DecisaoEmPauta> buscar(Id decisao);

  void excluir(Id decisao);

  List<Regra> regras();

  /** Sem identificador, cria uma nova. */
  void salvarRegra(Id regra, Dinheiro limite, int dias);

  void excluirRegra(Id regra);

  void registrarPausa();
}
