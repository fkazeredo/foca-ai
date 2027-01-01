package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.regra.Freada;
import com.fksoftwares.focaai.domain.regra.Impulso;
import com.fksoftwares.focaai.domain.regra.Momento;
import java.util.Optional;

/** Todo botão que atende a um impulso passa por aqui antes de agir. */
public interface AntesDeAgirPort {
  /** Um impulso que está acontecendo agora. */
  Impulso impulso(Momento momento);

  /** A regra que entra na frente, se alguma valer. Não grava nada. */
  Optional<Freada> avaliar(Impulso impulso);

  /** Nenhuma regra valia. Fica contado, para o app poder sugerir uma. */
  void passar(Impulso impulso);

  /** A pessoa fez o que tinha combinado. Lazer e hora de dormir já ficam resolvidos. */
  void seguir(Impulso impulso);

  /** Gasta uma exceção ou, sem nenhuma, registra que foi fora da regra. */
  void abrirExcecao(Impulso impulso, String motivo);

  /** Algo que não dependia da pessoa. Não gasta exceção, mas pede que ela conte o que foi. */
  void relatarImprevisto(Impulso impulso, String oQueHouve);
}
