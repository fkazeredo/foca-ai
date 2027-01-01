package com.fksoftwares.focaai.domain.item;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Tira da própria tarefa um passo pequeno. O primeiro da lista é o que mais combina. */
public final class PrimeiroPassoService {
  private final Vocabulario vocabulario;

  public PrimeiroPassoService(Vocabulario vocabulario) {
    this.vocabulario = vocabulario;
  }

  public List<Texto> sugerir(Item item, LocalDate dia, Impedimento impedimento) {
    var passos = new ArrayList<Texto>();
    if (impedimento == Impedimento.FALTA_ENERGIA) passos.add(Texto.de(Frase.PASSO_SO_OLHAR));
    item.proximoPasso(dia).map(Texto::livre).ifPresent(passos::add);
    if (impedimento == Impedimento.PERDI_O_FOCO) {
      passos.add(Texto.de(Frase.PASSO_FECHAR_O_RESTO));
      passos.add(Texto.de(Frase.PASSO_RELER));
    }
    vocabulario.primeirosPassos(item.titulo(dia)).stream().map(Texto::de).forEach(passos::add);
    if (impedimento == Impedimento.GRANDE_DEMAIS) passos.add(Texto.de(Frase.PASSO_UMA_LINHA));
    passos.add(Texto.de(Frase.PASSO_SEPARAR));
    passos.add(Texto.de(Frase.PASSO_MAIS_FACIL));
    return passos.stream().distinct().collect(Collectors.toList());
  }
}
