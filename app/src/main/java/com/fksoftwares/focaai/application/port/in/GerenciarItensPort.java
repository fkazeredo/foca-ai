package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.dia.ItemDoDia;
import com.fksoftwares.focaai.domain.item.Acao;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.shared.Alcance;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface GerenciarItensPort {
  List<Item> listar();

  Optional<Item> buscar(Id id);

  /** Sem identificador, anota algo novo. */
  Id salvar(Id id, PlanoDeItem plano);

  /**
   * Para o que se repete: muda só um dia, dele em diante ou todos. O que aparece junto com ele no
   * dia, por ser igual, muda também.
   */
  void editar(Id id, LocalDate dia, Alcance alcance, PlanoDeItem plano);

  /** Como ele aparece neste dia, com os iguais a ele. */
  Optional<ItemDoDia> noDia(Id id, LocalDate dia);

  void concluir(Id id, LocalDate dia);

  void reabrir(Id id, LocalDate dia);

  /** Aplica uma resposta dada na notificação, no pop-up ou dentro do aplicativo. */
  void responder(Id id, LocalDate dia, Acao acao);

  void mudarDeDia(Id id, LocalDate dia);

  /** Sai de todos os dias. Devolve como desfazer. */
  Runnable excluir(Id id);

  /** Para o que se repete: só um dia, dele em diante ou todos, com os iguais. Devolve como desfazer. */
  Runnable excluir(Id id, LocalDate dia, Alcance alcance);

  void alternarEtapa(Id id, LocalDate dia, int indice);

  void comecarPor(Id id, LocalDate dia, String passo);

  void guardarPista(Id id, LocalDate dia, String pista);

  void ajustarEstimativa(Id id, int minutos);

  /** Como a pessoa prefere dividir o tempo nessa tarefa. */
  void escolherMetodo(Id id, MetodoDeFoco metodo);

  /** Só uma tarefa vem antes de tudo em cada dia. */
  void porEmPrimeiro(Id id, LocalDate dia, boolean sim);
}
