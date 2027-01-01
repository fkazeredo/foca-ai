package com.fksoftwares.focaai.domain.regra;

import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.util.Optional;

/** Uma regra pronta, tirada do que aconteceu. Nada muda até a pessoa aceitar. */
public final class Sugestao {
  private final Id regra;
  private final Termos termos;
  private final Texto motivo;
  private final boolean trocar;

  private Sugestao(Id regra, Termos termos, Texto motivo, boolean trocar) {
    this.regra = regra;
    this.termos = termos;
    this.motivo = motivo;
    this.trocar = trocar;
  }

  /** @param regra nula para criar uma; senão, a que passa a dizer isto */
  static Sugestao deUsar(Id regra, Termos termos, Texto motivo) {
    return new Sugestao(regra, termos, motivo, false);
  }

  static Sugestao deTrocar(Regra regra, Termos termos, Texto motivo) {
    return new Sugestao(regra.id(), termos, motivo, true);
  }

  public Optional<Id> regra() {
    return Optional.ofNullable(regra);
  }

  public Termos termos() {
    return termos;
  }

  public Texto motivo() {
    return motivo;
  }

  /** A regra existe e não está ajudando: falta escolher outra coisa para fazer no lugar. */
  public boolean trocar() {
    return trocar;
  }
}
