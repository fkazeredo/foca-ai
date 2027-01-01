package com.fksoftwares.focaai.domain.decisao;

import com.fksoftwares.focaai.domain.regra.Impulso;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** O que a própria pessoa disse depois de decisões parecidas. */
public final class Retrospecto {
  private static final int ULTIMAS = 5;
  private static final int MINIMO = 3;

  private final List<Decisao> avaliadas;

  private Retrospecto(List<Decisao> avaliadas) {
    this.avaliadas = avaliadas;
  }

  public static Retrospecto de(Collection<Decisao> decisoes, Caminho caminho) {
    return new Retrospecto(
        decisoes.stream()
            .filter(decisao -> decisao.reflexao().dilema().caminho() == caminho)
            .filter(decisao -> decisao.avaliacao().isPresent())
            .sorted(Comparator.comparing(Decisao::quando).reversed())
            .collect(Collectors.toList()));
  }

  /** O que não valeu a pena, para procurar um padrão. */
  public List<Impulso> arrependimentos() {
    return ultimas().stream()
        .filter(Decisao::naoValeu)
        .map(decisao -> decisao.reflexao().dilema().impulso(decisao.quando()))
        .collect(Collectors.toList());
  }

  private List<Decisao> ultimas() {
    return avaliadas.subList(0, Math.min(ULTIMAS, avaliadas.size()));
  }

  private long naoValeram() {
    return ultimas().stream().filter(Decisao::naoValeu).count();
  }

  /** Com menos de três respostas, o passado ainda não diz nada. */
  public Optional<Texto> texto() {
    int quantas = ultimas().size();
    if (quantas < MINIMO) return Optional.empty();
    long ruins = naoValeram();
    if (ruins == 0) return Optional.of(Texto.de(Frase.TODAS_VALERAM, quantas));
    if (ruins == 1) return Optional.of(Texto.de(Frase.UMA_NAO_VALEU, quantas));
    return Optional.of(
        ruins == quantas
            ? Texto.de(Frase.NENHUMA_VALEU, quantas)
            : Texto.de(Frase.VARIAS_NAO_VALERAM, quantas, ruins));
  }

  boolean pesaContra() {
    return ultimas().size() >= MINIMO && naoValeram() * 2 > ultimas().size();
  }
}
