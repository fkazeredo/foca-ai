package com.fksoftwares.focaai.domain.decisao;

import com.fksoftwares.focaai.domain.shared.Dinheiro;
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
  private static final int PARA_SUGERIR_REGRA = 2;
  private static final long PASSO_DO_LIMITE = 5_000;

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

  /** O maior valor redondo que teria segurado todas as que não valeram a pena. */
  public Optional<Dinheiro> limiteSugerido() {
    var ruins = avaliadas.stream().filter(Decisao::naoValeu).collect(Collectors.toList());
    if (ruins.size() < PARA_SUGERIR_REGRA) return Optional.empty();
    long menor =
        ruins.stream()
            .mapToLong(decisao -> decisao.reflexao().dilema().valor().emCentavos())
            .min()
            .orElse(0);
    return Optional.of(
        Dinheiro.centavos(Math.max(0, menor - 1) / PASSO_DO_LIMITE * PASSO_DO_LIMITE));
  }
}
