package com.fksoftwares.focaai.domain.item;

import com.fksoftwares.focaai.domain.shared.Virada;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

/** Traduz "mais tarde" e "amanhã" em uma hora. */
public final class AdiamentoService {
  private static final LocalTime NOITE = LocalTime.of(19, 0);
  private static final LocalTime MANHA = LocalTime.of(9, 0);
  private static final int ANTECEDENCIA_DA_NOITE = 30;

  /** Vazio quando a resposta não é um adiamento. */
  public Optional<LocalDateTime> novaHora(Acao acao, Item item, LocalDateTime agora) {
    switch (acao) {
      case EM_10_MIN:
        return Optional.of(agora.plusMinutes(10));
      case EM_30_MIN:
        return Optional.of(agora.plusMinutes(30));
      case MAIS_TARDE:
        var noite = agora.toLocalDate().atTime(NOITE);
        return Optional.of(
            agora.isBefore(noite.minusMinutes(ANTECEDENCIA_DA_NOITE)) ? noite : agora.plusHours(1));
      case AMANHA:
        var amanha = Virada.dia(agora).plusDays(1);
        return Optional.of(Virada.momento(amanha, item.plano().quando().hora().orElse(MANHA)));
      case EM_3_DIAS:
        return Optional.of(agora.toLocalDate().plusDays(3).atTime(NOITE));
      default:
        return Optional.empty();
    }
  }
}
