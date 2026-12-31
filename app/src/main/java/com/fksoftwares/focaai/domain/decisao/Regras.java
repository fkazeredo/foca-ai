package com.fksoftwares.focaai.domain.decisao;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** As regras da pessoa, da menor para a maior. */
public final class Regras {
  private final List<Regra> lista;

  public Regras(Collection<Regra> regras) {
    this.lista =
        regras.stream()
            .sorted(Comparator.comparingLong(regra -> regra.limite().emCentavos()))
            .collect(Collectors.toList());
  }

  public List<Regra> todas() {
    return lista;
  }

  /** Quando mais de uma serve, vale a de maior valor. */
  public Optional<Regra> para(Dilema dilema) {
    return lista.stream().filter(regra -> regra.vale(dilema)).reduce((menor, maior) -> maior);
  }

  /** Duas regras com o mesmo valor diriam coisas diferentes sobre a mesma compra. */
  public void aceitar(Regra nova) {
    exigir(
        lista.stream()
            .filter(outra -> !outra.id().equals(nova.id()))
            .noneMatch(outra -> outra.limite().equals(nova.limite())),
        Frase.ERRO_REGRA_REPETIDA);
  }
}
