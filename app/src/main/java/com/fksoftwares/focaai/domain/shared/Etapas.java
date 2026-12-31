package com.fksoftwares.focaai.domain.shared;

import static com.fksoftwares.focaai.domain.shared.RegraVioladaException.exigir;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Lista ordenada e imutável de passos. */
public final class Etapas {
  private final List<Etapa> lista;

  private Etapas(List<Etapa> lista) {
    this.lista = List.copyOf(lista);
  }

  public static Etapas de(List<String> textos) {
    return new Etapas(
        textos.stream()
            .filter(texto -> !texto.isBlank())
            .map(texto -> new Etapa(texto, false))
            .collect(Collectors.toList()));
  }

  public static Etapas reconstituir(List<Etapa> etapas) {
    return new Etapas(etapas);
  }

  public List<Etapa> todas() {
    return lista;
  }

  public List<String> textos() {
    return lista.stream().map(Etapa::texto).collect(Collectors.toList());
  }

  public int feitas() {
    return (int) lista.stream().filter(Etapa::feita).count();
  }

  public Optional<String> proxima() {
    return lista.stream().filter(etapa -> !etapa.feita()).map(Etapa::texto).findFirst();
  }

  public Etapas alternar(int indice) {
    exigir(indice >= 0 && indice < lista.size(), Frase.ERRO_ETAPA_SUMIU);
    var nova = new ArrayList<>(lista);
    nova.set(indice, lista.get(indice).alternada());
    return new Etapas(nova);
  }

  /** Coloca um passo menor na frente do que está aberto. O que já é o próximo não se repete. */
  public Etapas incluirAgora(String texto) {
    if (proxima().filter(texto.trim()::equals).isPresent()) return this;
    var nova = new ArrayList<>(lista);
    int posicao = 0;
    while (posicao < nova.size() && nova.get(posicao).feita()) posicao++;
    nova.add(posicao, new Etapa(texto, false));
    return new Etapas(nova);
  }

  /** Troca o roteiro mantendo marcadas as etapas que continuam existindo. */
  public Etapas trocarPor(List<String> textos) {
    var feitas =
        lista.stream().filter(Etapa::feita).map(Etapa::texto).collect(Collectors.toList());
    var nova = new ArrayList<Etapa>();
    for (var etapa : de(textos).lista) nova.add(new Etapa(etapa.texto(), feitas.remove(etapa.texto())));
    return new Etapas(nova);
  }
}
