package com.fksoftwares.focaai.application.usecase;

import com.fksoftwares.focaai.application.port.out.TextosPort;
import com.fksoftwares.focaai.domain.historico.Panorama;
import com.fksoftwares.focaai.domain.historico.Registro;
import com.fksoftwares.focaai.domain.historico.TipoDeRegistro;
import com.fksoftwares.focaai.domain.shared.Feriado;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Transforma o panorama em texto para sair do aplicativo. */
final class RelatorioDoHistorico {
  private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

  private final TextosPort textos;

  RelatorioDoHistorico(TextosPort textos) {
    this.textos = textos;
  }

  String texto(Panorama panorama) {
    var periodo = panorama.periodo();
    var linhas =
        new ArrayList<>(
            List.of(
                frase(Frase.NOME_DO_APP),
                frase(Frase.RELATORIO_PERIODO, periodo.inicio(), periodo.fim()),
                "",
                frase(Frase.RELATORIO_FOCO, panorama.segundosEmFoco() / 60),
                frase(Frase.RELATORIO_FEITOS, panorama.quantos(TipoDeRegistro.FEITO)),
                frase(Frase.RELATORIO_PULADOS, panorama.quantos(TipoDeRegistro.PULADO)),
                frase(Frase.RELATORIO_ABANDONADOS, panorama.quantos(TipoDeRegistro.ABANDONADO)),
                ""));
    for (var feriado : panorama.feriados()) linhas.add(linha(feriado));
    for (var registro : panorama.registros()) linhas.add(linha(registro));
    return String.join("\n", linhas);
  }

  private String linha(Feriado feriado) {
    var linha = frase(Frase.DATA, feriado.dia()) + "  " + frase(Frase.REGISTRO_FERIADO);
    return feriado.nome().isEmpty() ? linha : linha + ": " + feriado.nome();
  }

  private String linha(Registro registro) {
    var linha =
        frase(Frase.DATA, registro.dia())
            + "  "
            + hora(registro)
            + "  "
            + nome(registro);
    if (!registro.titulo().isEmpty()) linha += ": " + registro.titulo();
    return registro.segundos() > 0
        ? linha + " " + frase(Frase.RELATORIO_DURACAO, registro.segundos() / 60)
        : linha;
  }

  String csv(Panorama panorama) {
    var linhas = new ArrayList<>(List.of("\uFEFF" + frase(Frase.RELATORIO_COLUNAS)));
    for (var registro : panorama.todos())
      linhas.add(
          String.join(
              ";",
              registro.dia().toString(),
              hora(registro),
              nome(registro),
              Celula.de(registro.titulo()),
              "" + registro.segundos() / 60,
              registro.valor().emCentavos() / 100
                  + ","
                  + String.format("%02d", registro.valor().emCentavos() % 100)));
    return String.join("\n", linhas) + "\n";
  }

  private String nome(Registro registro) {
    return frase(Frase.valueOf("REGISTRO_" + registro.tipo()));
  }

  private String frase(Frase frase, Object... argumentos) {
    return textos.ler(Texto.de(frase, argumentos));
  }

  private String hora(Registro registro) {
    return registro.quando().format(HORA);
  }
}
