package com.fksoftwares.focaai.domain.regra;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.RegraVioladaException;
import com.fksoftwares.focaai.domain.shared.Virada;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** As regras de fábrica, com o que a pessoa mudou nelas, e as que ela criou. */
public final class Regras {
  private final List<Regra> lista;
  private final LocalDate hoje;

  public Regras(Collection<Regra> guardadas, Exemplos exemplos, LocalDateTime agora) {
    this.hoje = Virada.dia(agora);
    Map<Id, Regra> todas = new LinkedHashMap<>();
    for (var regra : Regra.deFabrica(exemplos)) todas.put(regra.id(), regra);
    for (var regra : guardadas) todas.put(regra.id(), regra);
    this.lista =
        todas.values().stream()
            .filter(regra -> regra.termos(hoje).isPresent())
            .sorted(
                Comparator.comparing((Regra regra) -> termos(regra).momento())
                    .thenComparing(regra -> !regra.deFabrica()))
            .collect(Collectors.toList());
  }

  private Termos termos(Regra regra) {
    return regra.termos(hoje).orElseThrow();
  }

  public List<Regra> todas() {
    return lista;
  }

  public Regra exigirRegra(Id id) {
    return lista.stream()
        .filter(regra -> regra.id().equals(id))
        .findFirst()
        .orElseThrow(() -> new RegraVioladaException(Frase.ERRO_REGRA_SUMIU));
  }

  /** Quando mais de uma serve, vale a mais firme. */
  Optional<Regra> para(Impulso impulso, int vez) {
    return lista.stream()
        .filter(regra -> termos(regra).vale(impulso, vez))
        .min(
            Comparator.comparingInt((Regra regra) -> termos(regra).excecoes())
                .thenComparing(regra -> -termos(regra).espera())
                .thenComparing(regra -> -termos(regra).limite().emCentavos()));
  }

  /** O que a pessoa combinou para o que ela mesma conta, sem olhar o que já aconteceu. */
  public Optional<Termos> para(Impulso impulso) {
    return para(impulso, 1).map(this::termos);
  }

  boolean ligada(Momento momento) {
    return lista.stream()
        .map(this::termos)
        .anyMatch(termos -> termos.momento() == momento && termos.ligada());
  }

  /** Duas regras para a mesma situação diriam coisas diferentes. */
  public void aceitar(Id id, Termos novos) {
    exigir(
        lista.stream()
            .filter(outra -> !outra.id().equals(id))
            .map(this::termos)
            .noneMatch(outros -> outros.ligada() && outros.mesmaSituacao(novos)),
        Frase.ERRO_REGRA_REPETIDA);
  }
}
