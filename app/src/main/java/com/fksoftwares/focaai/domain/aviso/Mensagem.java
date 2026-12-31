package com.fksoftwares.focaai.domain.aviso;

/** O texto que aparece fora do aplicativo, onde outras pessoas podem ler. */
public final class Mensagem {
  private final String titulo;
  private final String texto;

  private Mensagem(String titulo, String texto) {
    this.titulo = titulo;
    this.texto = texto;
  }

  public static Mensagem de(Aviso aviso, boolean mostrarTitulos) {
    var nome = mostrarTitulos ? aviso.titulo() : "Foca Aí";
    switch (aviso.tipo()) {
      case ALARME:
        return new Mensagem(nome, "Alarme");
      case TAREFA:
        return new Mensagem(nome, "Está na hora");
      case ROTINA:
        return new Mensagem(nome, "Hora de começar a rotina");
      case COMPROMISSO:
        return new Mensagem(nome, "Compromisso chegando");
      case PREPARAR:
        return new Mensagem(nome, "Hora de se preparar");
      case SAIR:
        return new Mensagem(nome, "Hora de sair");
      case FIM_DO_FOCO:
        return new Mensagem("Bloco terminado", mostrarTitulos ? nome : "Escolha o que fazer agora");
      case FIM_DO_DESCANSO:
        return new Mensagem("Descanso terminado", "Volte quando quiser");
      case ULTIMA_ETAPA:
        return new Mensagem("Faltam 5 minutos", "Escolha a última etapa");
      case RUA_VOLTA:
        return new Mensagem("Confira as horas", "Falta pouco para o horário que você escolheu");
      case DESEJO:
        return new Mensagem(nome, "Ainda faz sentido para você?");
      case DICA:
        return new Mensagem("Tem um minuto?", "Uma sugestão para agora");
      default:
        return new Mensagem("Foca Aí", "Vale conferir como está o seu plano");
    }
  }

  public String titulo() {
    return titulo;
  }

  public String texto() {
    return texto;
  }
}
