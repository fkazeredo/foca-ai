package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.domain.historico.Panorama;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/** Transforma o panorama em texto para sair do aplicativo. */
final class RelatorioDoHistorico {
  private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
  private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
  private static final Map<TipoDeRegistro, String> NOMES =
      Map.ofEntries(
          Map.entry(TipoDeRegistro.TAREFA_CONCLUIDA, "Tarefa concluída"),
          Map.entry(TipoDeRegistro.ROTINA_CONCLUIDA, "Rotina concluída"),
          Map.entry(TipoDeRegistro.FOCO, "Foco"),
          Map.entry(TipoDeRegistro.DESCANSO, "Descanso"),
          Map.entry(TipoDeRegistro.ALARME_DISPENSADO, "Alarme"),
          Map.entry(TipoDeRegistro.ADIAMENTO, "Adiado"),
          Map.entry(TipoDeRegistro.DISTRACAO, "Anotação"),
          Map.entry(TipoDeRegistro.SAIDA, "Saída"),
          Map.entry(TipoDeRegistro.COMPRA_ADIADA, "Compra adiada"),
          Map.entry(TipoDeRegistro.COMPRA_DESCARTADA, "Compra descartada"),
          Map.entry(TipoDeRegistro.COMPRA_FEITA, "Compra feita"),
          Map.entry(TipoDeRegistro.PAUSA, "Pausa"));

  String texto(Panorama panorama) {
    var texto = new StringBuilder("Foca Aí\n");
    texto
        .append(panorama.periodo().inicio().format(DIA))
        .append(" a ")
        .append(panorama.periodo().fim().format(DIA))
        .append("\n\nTempo em foco: ")
        .append(panorama.segundosEmFoco() / 60)
        .append(" min\nTarefas concluídas: ")
        .append(panorama.quantos(TipoDeRegistro.TAREFA_CONCLUIDA))
        .append("\nRotinas concluídas: ")
        .append(panorama.quantos(TipoDeRegistro.ROTINA_CONCLUIDA))
        .append("\n");
    for (var registro : panorama.registros())
      texto
          .append("\n")
          .append(registro.dia().format(DIA))
          .append("  ")
          .append(hora(registro))
          .append("  ")
          .append(NOMES.get(registro.tipo()))
          .append(": ")
          .append(registro.titulo())
          .append(registro.segundos() > 0 ? " (" + registro.segundos() / 60 + " min)" : "");
    return texto.toString();
  }

  String csv(Panorama panorama) {
    var texto = new StringBuilder("\uFEFFdia;hora;tipo;titulo;minutos;valor\n");
    for (var registro : panorama.registros())
      texto
          .append(registro.dia())
          .append(";")
          .append(hora(registro))
          .append(";")
          .append(NOMES.get(registro.tipo()))
          .append(";")
          .append(celula(registro.titulo()))
          .append(";")
          .append(registro.segundos() / 60)
          .append(";")
          .append(registro.valor().emCentavos() / 100)
          .append(",")
          .append(String.format("%02d", registro.valor().emCentavos() % 100))
          .append("\n");
    return texto.toString();
  }

  private String hora(Registro registro) {
    return registro.horaConhecida() ? registro.quando().format(HORA) : "";
  }

  /** Planilhas executam células que começam com estes sinais; o apóstrofo impede. */
  private String celula(String texto) {
    var seguro = texto.matches("^[=+\\-@].*") ? "'" + texto : texto;
    return "\"" + seguro.replace("\"", "\"\"").replace("\n", " ") + "\"";
  }
}
