package com.fksoftwares.focaai.adapter.out.arquivo;

import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import java.io.IOException;
import java.io.OutputStream;

final class PaginasPdf {
  private static final int LARGURA = 595;
  private static final int ALTURA = 842;
  private static final int MARGEM = 48;
  private static final int LINHA = 20;

  void escrever(String texto, OutputStream destino) throws IOException {
    var tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
    tinta.setTextSize(12);
    var documento = new PdfDocument();
    try {
      PdfDocument.Page pagina = null;
      int y = ALTURA;
      int numero = 0;
      for (var paragrafo : texto.split("\n", -1)) {
        var resto = paragrafo;
        do {
          if (y > ALTURA - MARGEM) {
            if (pagina != null) documento.finishPage(pagina);
            pagina =
                documento.startPage(
                    new PdfDocument.PageInfo.Builder(LARGURA, ALTURA, ++numero).create());
            y = MARGEM + LINHA;
          }
          int cabem = quebra(tinta, resto);
          pagina.getCanvas().drawText(resto.substring(0, cabem).trim(), MARGEM, y, tinta);
          y += LINHA;
          resto = resto.substring(cabem);
        } while (!resto.isEmpty());
      }
      if (pagina != null) documento.finishPage(pagina);
      documento.writeTo(destino);
    } finally {
      documento.close();
    }
  }

  private int quebra(Paint tinta, String texto) {
    int cabem = tinta.breakText(texto, true, LARGURA - 2f * MARGEM, null);
    int espaco = cabem < texto.length() ? texto.lastIndexOf(' ', cabem) : -1;
    return espaco > 0 ? espaco + 1 : cabem;
  }
}
