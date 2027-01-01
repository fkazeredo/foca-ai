package com.fksoftwares.focaai.domain.item;

import com.fksoftwares.focaai.domain.shared.Ritmo;
import java.time.LocalDateTime;
import java.util.Optional;

/** Traduz "mais tarde" e "amanhã" em uma hora. */
public final class AdiamentoService {
  private static final int ANTECEDENCIA_DA_NOITE = 30;

  /** Minutos a mais, e não outra hora para começar. */
  public boolean pedeMaisTempo(Acao acao) {
    return acao == Acao.EM_10_MIN || acao == Acao.EM_30_MIN;
  }

  /** Vazio quando a resposta não é um adiamento. */
  public Optional<LocalDateTime> novaHora(Acao acao, Item item, LocalDateTime agora, Ritmo ritmo) {
    switch (acao) {
      case EM_10_MIN:
        return Optional.of(agora.plusMinutes(10));
      case EM_30_MIN:
        return Optional.of(agora.plusMinutes(30));
      case MAIS_TARDE:
        var noite = agora.toLocalDate().atTime(ritmo.noite());
        return Optional.of(
            agora.isBefore(noite.minusMinutes(ANTECEDENCIA_DA_NOITE)) ? noite : agora.plusHours(1));
      case AMANHA:
        var amanha = agora.toLocalDate().plusDays(1);
        return item.plano().quando().momento(amanha).or(() -> Optional.of(amanha.atTime(ritmo.manha())));
      case EM_3_DIAS:
        return Optional.of(agora.toLocalDate().plusDays(3).atTime(ritmo.noite()));
      default:
        return Optional.empty();
    }
  }
}
