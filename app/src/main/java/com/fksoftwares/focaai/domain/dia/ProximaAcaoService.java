package com.fksoftwares.focaai.domain.dia;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Optional;

/** Decide o que mostrar em "Agora": o que foi fixado, depois o que já chegou na hora. */
public final class ProximaAcaoService {
  private static final Comparator<ItemDoDia> ORDEM =
      Comparator.comparing((ItemDoDia item) -> !item.fixado())
          .thenComparing(item -> item.comeca().isEmpty())
          .thenComparing(ItemDoDia::prioridade);

  public Optional<ItemDoDia> escolher(Dia dia, LocalDateTime agora) {
    return dia.itens().stream()
        .filter(item -> item.tipo() != ItemDoDia.Tipo.COMPROMISSO)
        .filter(item -> !item.feito())
        .filter(item -> item.fixado() || item.comeca().filter(agora::isBefore).isEmpty())
        .min(ORDEM);
  }
}
