package com.fksoftwares.focaai.adapter.out.memoria;

import com.fksoftwares.focaai.application.port.out.ArquivoPort;
import com.fksoftwares.focaai.domain.relatorio.Documento;

/** Não grava nada: a demonstração nunca toca nos arquivos da pessoa. */
public final class ArquivoMemoriaAdapter implements ArquivoPort {
  @Override
  public void gravarPdf(String destino, String texto) {}

  @Override
  public void gravarRelatorio(String destino, Documento documento) {}

  @Override
  public void gravarTexto(String destino, String texto) {}

  @Override
  public void criarCopia(String destino, char[] senha) {}

  @Override
  public void restaurarCopia(String origem, char[] senha) {}
}
