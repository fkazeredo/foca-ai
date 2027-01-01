package com.fksoftwares.focaai.application.usecase;

/** Um texto livre dentro de uma planilha. */
final class Celula {
  private Celula() {}

  /** Planilhas executam células que começam com estes sinais; o apóstrofo impede. */
  static String de(String texto) {
    var seguro = texto.matches("^[=+\\-@].*") ? "'" + texto : texto;
    return "\"" + seguro.replace("\"", "\"\"").replace("\n", " ") + "\"";
  }
}
