package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.regra.Exemplos;
import com.fksoftwares.focaai.domain.regra.Sugestao;
import com.fksoftwares.focaai.domain.regra.Termos;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.List;
import java.util.Optional;

public interface GerenciarRegrasPort {
  List<RegraEmUso> regras();

  /** Sem identificador, cria uma nova. O que afrouxa só vale no dia seguinte. */
  void salvar(Id regra, Termos termos);

  void ligar(Id regra, boolean sim);

  /** Desiste da mudança marcada para amanhã. */
  void manter(Id regra);

  void apagar(Id regra);

  /** No máximo uma, e só quando há um padrão. */
  Optional<Sugestao> sugestao();

  void aceitar(Sugestao sugestao);

  /** Silencia o assunto por duas semanas. */
  void recusar(Sugestao sugestao);

  /** O que sugerir no lugar de cada impulso. */
  Exemplos exemplos();
}
