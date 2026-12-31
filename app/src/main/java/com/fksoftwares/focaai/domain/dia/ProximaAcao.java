package com.fksoftwares.focaai.domain.dia;

/** O que mostrar em "Agora" e por quê. */
public final class ProximaAcao {
  public enum Motivo {
    CHEGOU,
    CABE_AGORA
  }

  private final ItemDoDia item;
  private final Motivo motivo;

  ProximaAcao(ItemDoDia item, Motivo motivo) {
    this.item = item;
    this.motivo = motivo;
  }

  public ItemDoDia item() {
    return item;
  }

  public Motivo motivo() {
    return motivo;
  }
}
