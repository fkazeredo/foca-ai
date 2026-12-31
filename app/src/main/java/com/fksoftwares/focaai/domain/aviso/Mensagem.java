package com.fksoftwares.focaai.domain.aviso;

import com.fksoftwares.focaai.domain.item.Conversa;
import com.fksoftwares.focaai.domain.item.Resposta;
import java.util.List;

/** O texto que aparece fora do aplicativo, onde outras pessoas podem ler. */
public final class Mensagem {
  private final String titulo;
  private final String texto;
  private final List<Resposta> respostas;

  private Mensagem(String titulo, String texto, List<Resposta> respostas) {
    this.titulo = titulo;
    this.texto = texto;
    this.respostas = respostas;
  }

  public static Mensagem de(Conversa conversa, boolean mostrarTitulos) {
    return mostrarTitulos
        ? new Mensagem(conversa.titulo(), conversa.apoio(), conversa.respostas())
        : new Mensagem("Foca Aí", "Tem um objetivo esperando você", conversa.respostas());
  }

  public static Mensagem de(Aviso aviso, boolean mostrarTitulos) {
    switch (aviso.tipo()) {
      case FIM_DO_FOCO:
        return simples("Bloco terminado", mostrarTitulos ? aviso.titulo() : "Qual o próximo passo?");
      case FIM_DO_DESCANSO:
        return simples("Descanso terminado", "Volte quando quiser");
      case ULTIMA_ETAPA:
        return simples("Faltam 5 minutos", "Escolha a última etapa");
      case VARIOS:
        return simples(aviso.titulo(), "Uma olhada rápida e o dia fica em ordem");
      case RUA_VOLTA:
        return simples("Confira as horas", "Falta pouco para o horário que você escolheu");
      case DICA:
        return simples("Tem um minuto?", "Uma ideia para o próximo passo");
      default:
        return simples("Foca Aí", "Vale conferir como está o seu plano");
    }
  }

  private static Mensagem simples(String titulo, String texto) {
    return new Mensagem(titulo, texto, List.of());
  }

  public String titulo() {
    return titulo;
  }

  public String texto() {
    return texto;
  }

  public List<Resposta> respostas() {
    return respostas;
  }
}
