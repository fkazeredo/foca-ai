package com.fksoftwares.focaai.application.port.in;

import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.Optional;

/** Uma linha da tela da rotina: algo que já existia ou que está entrando agora. */
public final class ItemDaRotina {
  private final Id id;
  private final PlanoDeItem plano;

  /** @param id nulo quando o item ainda não existe */
  public ItemDaRotina(Id id, PlanoDeItem plano) {
    this.id = id;
    this.plano = plano;
  }

  public Optional<Id> id() {
    return Optional.ofNullable(id);
  }

  public PlanoDeItem plano() {
    return plano;
  }
}
