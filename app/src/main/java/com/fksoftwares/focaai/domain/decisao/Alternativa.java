package com.fksoftwares.focaai.domain.decisao;

import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;

/** Uma resposta possível e o quanto ela pesa. Cada uma pertence ao fato que a pessoa contou. */
public enum Alternativa {
  BEM(Peso.NEUTRO),
  CANSACO(Peso.CONTRA),
  RAIVA(Peso.CONTRA),
  EMPOLGACAO(Peso.CONTRA),
  NAO_ESTOU_BEM(Peso.NEUTRO),
  DESCOBRI_HOJE(Peso.CONTRA),
  HA_DIAS(Peso.NEUTRO),
  HA_SEMANAS(Peso.A_FAVOR),
  TENHO_E_FUNCIONA(Peso.CONTRA),
  TENHO_E_NAO_ATENDE(Peso.A_FAVOR),
  NAO_TENHO(Peso.NEUTRO),
  ESPERAR_NAO_MUDA(Peso.CONTRA),
  ACABA_A_PROMOCAO(Peso.CONTRA),
  ESPERAR_PREJUDICA(Peso.A_FAVOR),
  PAGARIA_O_CHEIO(Peso.A_FAVOR),
  SO_NA_PROMOCAO(Peso.CONTRA),
  JA_SEPARADO(Peso.A_FAVOR),
  PARCELADO(Peso.CONTRA),
  FAZ_FALTA(Peso.GRAVE),
  TRANQUILO(Peso.NEUTRO),
  ARREPENDIDO(Peso.CONTRA),
  NAO_SEI(Peso.NEUTRO),
  VOLTA_SEPARADA(Peso.NEUTRO),
  VOLTA_NAO_SEPARADA(Peso.CONTRA),
  USARIA_A_VOLTA(Peso.GRAVE),
  PRIMEIRA_VEZ(Peso.NEUTRO),
  JA_PASSEI(Peso.CONTRA),
  PARAR_NAO_MUDA(Peso.CONTRA),
  PARAR_PREJUDICA(Peso.A_FAVOR),
  TEM_PRAZO(Peso.A_FAVOR),
  PODE_ESPERAR(Peso.CONTRA),
  RESOLVER(Peso.A_FAVOR),
  DESABAFAR(Peso.CONTRA),
  DEVOLVER(Peso.GRAVE),
  PODEM_LER(Peso.NEUTRO),
  NAO_PODEM_LER(Peso.CONTRA),
  FATO_NOVO(Peso.A_FAVOR),
  SO_A_VONTADE(Peso.CONTRA),
  PRESSAO(Peso.CONTRA),
  DECIDI_COM_CALMA(Peso.CONTRA),
  DECIDI_COM_PRESSA(Peso.A_FAVOR),
  NAO_LEMBRO(Peso.NEUTRO),
  VOLTA_FACIL(Peso.A_FAVOR),
  VOLTA_DIFICIL(Peso.CONTRA),
  SEM_VOLTA(Peso.GRAVE),
  MANTER_NAO_MUDA(Peso.CONTRA),
  MANTER_PREJUDICA(Peso.A_FAVOR);

  private final Peso peso;

  Alternativa(Peso peso) {
    this.peso = peso;
  }

  Peso peso() {
    return peso;
  }

  public Texto texto() {
    return Texto.de(Frase.valueOf("RESPOSTA_" + name()));
  }

  /** O mesmo fato, dito de volta para a pessoa. O que é neutro não vira motivo. */
  Motivo motivo() {
    return new Motivo(Texto.de(Frase.valueOf("MOTIVO_" + name())), peso);
  }
}
