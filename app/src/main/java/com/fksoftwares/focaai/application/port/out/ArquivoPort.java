package com.fksoftwares.focaai.application.port.out;

/** Grava e lê arquivos no lugar que a pessoa escolheu. */
public interface ArquivoPort {
  void gravarPdf(String destino, String texto);

  void gravarTexto(String destino, String texto);

  void criarCopia(String destino, char[] senha);

  /** Só troca os dados atuais depois de abrir e validar a cópia inteira. */
  void restaurarCopia(String origem, char[] senha);
}
