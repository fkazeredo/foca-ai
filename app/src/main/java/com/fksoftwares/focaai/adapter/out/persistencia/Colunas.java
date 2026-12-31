package com.fksoftwares.focaai.adapter.out.persistencia;

import com.fksoftwares.focaai.domain.shared.Etapa;
import com.fksoftwares.focaai.domain.shared.Etapas;
import com.fksoftwares.focaai.domain.shared.Id;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Conversões entre colunas de texto e valores do domínio. */
final class Colunas {
  private Colunas() {}

  static String texto(Object valor) {
    return valor == null ? null : valor.toString();
  }

  static LocalDate data(String coluna) {
    return coluna == null ? null : LocalDate.parse(coluna);
  }

  static LocalTime hora(String coluna) {
    return coluna == null ? null : LocalTime.parse(coluna);
  }

  static LocalDateTime instante(String coluna) {
    return coluna == null ? null : LocalDateTime.parse(coluna);
  }

  static List<Tabelas.EtapaLinha> linhas(Id dono, String grupo, Etapas etapas) {
    var linhas = new ArrayList<Tabelas.EtapaLinha>();
    for (var etapa : etapas.todas()) {
      var linha = new Tabelas.EtapaLinha();
      linha.dono = dono.valor();
      linha.grupo = grupo;
      linha.posicao = linhas.size();
      linha.texto = etapa.texto();
      linha.feita = etapa.feita();
      linhas.add(linha);
    }
    return linhas;
  }

  static Etapas etapas(List<Tabelas.EtapaLinha> linhas, String grupo) {
    var etapas = new ArrayList<Etapa>();
    for (var linha : linhas)
      if (linha.grupo.equals(grupo)) etapas.add(new Etapa(linha.texto, linha.feita));
    return Etapas.reconstituir(etapas);
  }
}
