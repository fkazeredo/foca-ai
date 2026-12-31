package com.fksoftwares.focaai.adapter.out.aviso;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.adapter.shared.AvisoIntent;
import com.fksoftwares.focaai.application.port.out.NotificadorPort;
import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Intensidade;
import com.fksoftwares.focaai.domain.aviso.Mensagem;
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

public final class NotificadorAndroidAdapter implements NotificadorPort {
  private static final String ALARMES = "alarmes";
  private static final String LEMBRETES = "lembretes";
  private static final String DISCRETOS = "discretos";
  private static final String FOCO = "foco";
  private static final int SESSAO = 1;
  private static final long DEZ_MINUTOS = 600_000;
  private final Context contexto;
  private final NotificationManager notificacoes;

  public NotificadorAndroidAdapter(Context contexto) {
    this.contexto = contexto;
    this.notificacoes = contexto.getSystemService(NotificationManager.class);
    criarCanais();
  }

  private void criarCanais() {
    var alarmes =
        new NotificationChannel(ALARMES, "Alarmes", NotificationManager.IMPORTANCE_HIGH);
    alarmes.enableVibration(true);
    alarmes.setSound(
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
        new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
    var foco =
        new NotificationChannel(FOCO, "Sessão em andamento", NotificationManager.IMPORTANCE_LOW);
    foco.setShowBadge(false);
    notificacoes.createNotificationChannels(
        List.of(
            alarmes,
            new NotificationChannel(LEMBRETES, "Lembretes", NotificationManager.IMPORTANCE_HIGH),
            new NotificationChannel(DISCRETOS, "Discretos", NotificationManager.IMPORTANCE_LOW),
            foco));
  }

  @Override
  public void mostrar(Aviso aviso, Mensagem mensagem) {
    int codigo = AvisoIntent.codigo(aviso);
    boolean alarme = aviso.intensidade() == Intensidade.ALARME;
    var construtor =
        base(canal(aviso.intensidade()), mensagem.titulo(), mensagem.texto())
            .setContentIntent(
                alarme
                    ? AvisoIntent.telaDeAlarme(contexto, aviso, codigo)
                    : AvisoIntent.telaPrincipal(contexto, destino(aviso)))
            .setAutoCancel(!alarme)
            .setCategory(alarme ? Notification.CATEGORY_ALARM : Notification.CATEGORY_REMINDER);
    if (alarme)
      construtor
          .setFullScreenIntent(AvisoIntent.telaDeAlarme(contexto, aviso, codigo), true)
          .setTimeoutAfter(DEZ_MINUTOS)
          .setDeleteIntent(responder(AvisoIntent.DISPENSAR, aviso, codigo));
    if (concluivel(aviso))
      construtor.addAction(acao("Concluir", responder(AvisoIntent.CONCLUIR, aviso, codigo)));
    if (alarme)
      construtor.addAction(acao("Parar", responder(AvisoIntent.DISPENSAR, aviso, codigo)));
    if (aviso.intensidade() != Intensidade.DISCRETO)
      construtor.addAction(acao("Adiar 10 min", responder(AvisoIntent.ADIAR, aviso, codigo)));
    var notificacao = construtor.build();
    if (alarme) notificacao.flags |= Notification.FLAG_INSISTENT;
    publicar(codigo, notificacao);
  }

  @Override
  public void retirar(Aviso aviso) {
    notificacoes.cancel(AvisoIntent.codigo(aviso));
  }

  @Override
  public void acompanhar(Optional<SessaoDeFoco> sessao) {
    if (sessao.isEmpty()) {
      notificacoes.cancel(SESSAO);
      return;
    }
    var atual = sessao.get();
    var construtor =
        base(
                FOCO,
                atual.descanso() ? "Descanso" : "Em foco",
                atual.pausada() ? "Pausado" : "Toque para voltar")
            .setContentIntent(AvisoIntent.telaPrincipal(contexto, "foco"))
            .setOngoing(true)
            .setShowWhen(false);
    if (!atual.pausada()) mostrarContagem(construtor, atual);
    publicar(SESSAO, construtor.build());
  }

  private void mostrarContagem(Notification.Builder construtor, SessaoDeFoco sessao) {
    var fim = sessao.terminaEm();
    long referencia =
        fim.isPresent()
            ? fim.get().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            : sessao.cronometro().referencia().epoch() - sessao.cronometro().acumulado() * 1000;
    construtor
        .setShowWhen(true)
        .setWhen(referencia)
        .setUsesChronometer(true)
        .setChronometerCountDown(fim.isPresent());
  }

  private Notification.Builder base(String canal, String titulo, String texto) {
    return new Notification.Builder(contexto, canal)
        .setSmallIcon(R.drawable.ic_aviso)
        .setColor(contexto.getColor(R.color.azul))
        .setVisibility(Notification.VISIBILITY_PRIVATE)
        .setContentTitle(titulo)
        .setContentText(texto);
  }

  private void publicar(int codigo, Notification notificacao) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        && contexto.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return;
    notificacoes.notify(codigo, notificacao);
  }

  private String canal(Intensidade intensidade) {
    switch (intensidade) {
      case ALARME:
        return ALARMES;
      case LEMBRETE:
        return LEMBRETES;
      default:
        return DISCRETOS;
    }
  }

  private String destino(Aviso aviso) {
    switch (aviso.tipo()) {
      case TAREFA:
        return "tarefa/" + aviso.origem().orElseThrow();
      case ROTINA:
        return "rotina/" + aviso.origem().orElseThrow() + "/" + aviso.quando().toLocalDate();
      case FIM_DO_FOCO:
      case FIM_DO_DESCANSO:
      case ULTIMA_ETAPA:
        return "foco";
      case RUA_PLANO:
      case RUA_VOLTA:
        return "rua";
      case DESEJO:
        return "listas/compras";
      case DICA:
        return "travado";
      case COMPROMISSO:
      case PREPARAR:
      case SAIR:
        return "agenda";
      default:
        return "hoje";
    }
  }

  private boolean concluivel(Aviso aviso) {
    return aviso.tipo() == TipoDeAviso.TAREFA || aviso.tipo() == TipoDeAviso.ROTINA;
  }

  private PendingIntent responder(String acao, Aviso aviso, int codigo) {
    return AvisoIntent.receptor(contexto, acao, aviso, codigo);
  }

  private Notification.Action acao(String nome, PendingIntent alvo) {
    return new Notification.Action.Builder(null, nome, alvo).build();
  }
}
