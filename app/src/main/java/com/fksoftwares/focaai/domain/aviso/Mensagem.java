package com.fksoftwares.focaai.domain.aviso;

import com.fksoftwares.focaai.domain.item.Conversa;
import com.fksoftwares.focaai.domain.item.Resposta;
import com.fksoftwares.focaai.domain.shared.Frase;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.util.List;

/** O texto que aparece fora do aplicativo, onde outras pessoas podem ler. */
public final class Mensagem {
  private final Texto titulo;
  private final Texto texto;
  private final List<Resposta> respostas;

  private Mensagem(Texto titulo, Texto texto, List<Resposta> respostas) {
    this.titulo = titulo;
    this.texto = texto;
    this.respostas = respostas;
  }

  public static Mensagem de(Conversa conversa, boolean mostrarTitulos) {
    return mostrarTitulos
        ? new Mensagem(conversa.titulo(), conversa.apoio(), conversa.respostas())
        : new Mensagem(
            Texto.de(Frase.NOME_DO_APP), Texto.de(Frase.OBJETIVO_ESPERANDO), conversa.respostas());
  }

  public static Mensagem de(Aviso aviso, boolean mostrarTitulos) {
    switch (aviso.tipo()) {
      case FIM_DO_FOCO:
        return new Mensagem(
            Texto.de(Frase.BLOCO_TERMINADO),
            mostrarTitulos ? Texto.livre(aviso.titulo()) : Texto.de(Frase.QUAL_O_PROXIMO_PASSO),
            List.of());
      case FIM_DO_DESCANSO:
        return simples(Frase.DESCANSO_TERMINADO, Frase.VOLTE_QUANDO_QUISER);
      case ULTIMA_ETAPA:
        return simples(Frase.FALTAM_5_MINUTOS, Frase.ESCOLHA_A_ULTIMA_ETAPA);
      case VARIOS:
        return new Mensagem(
            Texto.de(Frase.VARIAS_PARA_CONFIRMAR, aviso.titulo()),
            Texto.de(Frase.UMA_OLHADA_RAPIDA),
            List.of());
      case RUA_VOLTA:
        return simples(Frase.CONFIRA_AS_HORAS, Frase.FALTA_POUCO);
      case DECISAO:
        return simples(Frase.DECISAO_ESPERA_POR_VOCE, Frase.ABRA_QUANDO_PUDER);
      case COMPRAR_REMEDIO:
        return new Mensagem(
            mostrarTitulos
                ? Texto.de(Frase.COMPRAR_X, aviso.titulo())
                : Texto.de(Frase.TEM_ALGO_PARA_COMPRAR),
            Texto.de(Frase.TOQUE_EM_COMPREI_MAIS),
            List.of());
      case FIM_DO_SILENCIO:
        return new Mensagem(
            Texto.de(Frase.SILENCIO_TERMINOU),
            mostrarTitulos
                ? Texto.de(Frase.PASSARAM_EM_SILENCIO, aviso.titulo())
                : Texto.de(Frase.ALGO_PASSOU_EM_SILENCIO),
            List.of());
      case VALEU_A_PENA:
        return simples(Frase.UMA_PERGUNTA_RAPIDA, Frase.RESPONDA_COM_UM_TOQUE);
      default:
        return simples(Frase.NOME_DO_APP, Frase.CONFERIR_O_PLANO);
    }
  }

  private static Mensagem simples(Frase titulo, Frase texto) {
    return new Mensagem(Texto.de(titulo), Texto.de(texto), List.of());
  }

  public Texto titulo() {
    return titulo;
  }

  public Texto texto() {
    return texto;
  }

  public List<Resposta> respostas() {
    return respostas;
  }
}
