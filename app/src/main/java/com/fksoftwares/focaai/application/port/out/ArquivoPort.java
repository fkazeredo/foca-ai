package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.relatorio.Documento;

/** Grava e lê arquivos no lugar que a pessoa escolheu. */
public interface ArquivoPort {
  void gravarPdf(String destino, String texto);

  /** O mesmo relatório da tela, com as barras desenhadas. */
  void gravarRelatorio(String destino, Documento documento);

  void gravarTexto(String destino, String texto);

  /** Só termina bem depois de abrir o arquivo de novo e conferir o conteúdo. */
  void criarCopia(String destino, char[] senha);

  /** Só troca os dados atuais depois de abrir e validar a cópia inteira. */
  void restaurarCopia(String origem, char[] senha);
}
