package com.fksoftwares.focaai.application.port.out;

import com.fksoftwares.focaai.domain.shared.Texto;

/** Lê um texto no idioma da pessoa. */
public interface TextosPort {
  String ler(Texto texto);
}
