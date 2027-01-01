package com.fksoftwares.focaai.domain.decisao;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/** As compras que ainda não tiveram resposta. São poucas de propósito: não é uma lista para encher. */
public final class ComprasEmEspera {
  public static final int LIMITE = 3;

  private final List<Decisao> todas;

  private ComprasEmEspera(List<Decisao> todas) {
    this.todas = todas;
  }

  public static ComprasEmEspera de(Collection<Decisao> decisoes) {
    return new ComprasEmEspera(
        decisoes.stream()
            .filter(Decisao::compraSemResposta)
            .sorted(Comparator.comparing(decisao -> decisao.voltarEm().orElseThrow()))
            .collect(Collectors.toList()));
  }

  /** A que volta primeiro vem antes. */
  public List<Decisao> todas() {
    return todas;
  }

  /** @param decisao nula quando é uma compra nova; a que já espera não ocupa outro lugar */
  public boolean temLugarPara(Id decisao) {
    return todas.stream().filter(outra -> !outra.id().equals(decisao)).count() < LIMITE;
  }

  /** Quem não está bem só precisa de tempo: nesse caso, o limite não atrapalha. */
  public void receber(Decisao decisao) {
    exigir(
        !decisao.compraSemResposta()
            || decisao.reflexao().naoEstaBem()
            || temLugarPara(decisao.id()),
        Frase.ERRO_COMPRAS_DEMAIS,
        LIMITE);
  }
}
