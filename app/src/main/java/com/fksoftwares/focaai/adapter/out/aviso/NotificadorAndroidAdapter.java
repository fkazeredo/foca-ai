package com.fksoftwares.focaai.adapter.out.aviso;

import android.Manifest;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.PowerManager;
import android.provider.Settings;
import androidx.annotation.StringRes;
import com.fksoftwares.focaai.R;
import com.fksoftwares.focaai.adapter.shared.AvisoIntent;
import com.fksoftwares.focaai.adapter.shared.Textos;
import com.fksoftwares.focaai.application.port.out.NotificadorPort;
import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Intensidade;
import com.fksoftwares.focaai.domain.aviso.Mensagem;
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import com.fksoftwares.focaai.domain.foco.SessaoDeFoco;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Texto;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public final class NotificadorAndroidAdapter implements NotificadorPort {
  private static final String ALARMES = "alarmes";
  private static final String LEMBRETES = "lembretes";
  private static final String CONVERSA = "conversa";
  private static final String DISCRETOS = "discretos";
  private static final String FOCO = "foco";
  private static final int SESSAO = 1;
  private static final long DEZ_MINUTOS = 600_000;
  private static final int MAXIMO_DE_BOTOES = 3;
  private final Context contexto;
  private final NotificationManager notificacoes;
  private final Supplier<String> som;

  /** @param som o endereço do som dos alarmes; vazio usa o do aparelho */
  public NotificadorAndroidAdapter(Context contexto, Supplier<String> som) {
    this.contexto = contexto;
    this.som = som;
    this.notificacoes = contexto.getSystemService(NotificationManager.class);
    criarCanais();
  }

  private void criarCanais() {
    var foco = canal(FOCO, R.string.foco_em_andamento, NotificationManager.IMPORTANCE_LOW);
    foco.setShowBadge(false);
    var conversa = canal(CONVERSA, R.string.respostas, NotificationManager.IMPORTANCE_HIGH);
    conversa.setSound(null, null);
    conversa.enableVibration(false);
    notificacoes.createNotificationChannels(
        List.of(
            canal(LEMBRETES, R.string.lembretes, NotificationManager.IMPORTANCE_HIGH),
            conversa,
            canal(DISCRETOS, R.string.avisos_sem_som, NotificationManager.IMPORTANCE_LOW),
            foco));
    canalDeAlarme();
  }

  private NotificationChannel canal(String codigo, @StringRes int nome, int importancia) {
    return new NotificationChannel(codigo, contexto.getString(nome), importancia);
  }

  /** O som de um canal não muda depois de criado: cada som escolhido tem o seu canal. */
  private String canalDeAlarme() {
    var escolhido = som.get();
    var codigo = escolhido.isEmpty() ? ALARMES : ALARMES + "-" + escolhido.hashCode();
    if (notificacoes.getNotificationChannel(codigo) != null) return codigo;
    for (var antigo : notificacoes.getNotificationChannels())
      if (antigo.getId().startsWith(ALARMES))
        notificacoes.deleteNotificationChannel(antigo.getId());
    var alarmes = canal(codigo, R.string.alarmes, NotificationManager.IMPORTANCE_HIGH);
    alarmes.enableVibration(true);
    alarmes.setSound(
        escolhido.isEmpty()
            ? RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            : Uri.parse(escolhido),
        new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
    notificacoes.createNotificationChannel(alarmes);
    return codigo;
  }

  @Override
  public void mostrar(Aviso aviso, Mensagem mensagem) {
    if (aviso.intensidade() == Intensidade.ALARME) tocar(aviso, mensagem);
    else if (aviso.intensidade() == Intensidade.POP_UP && podeAbrirPopUp()) abrir(aviso, mensagem);
    else publicar(AvisoIntent.codigo(aviso), notificacao(aviso, mensagem).build());
  }

  private void tocar(Aviso aviso, Mensagem mensagem) {
    int codigo = AvisoIntent.codigo(aviso);
    var tela = AvisoIntent.telaDeAlarme(contexto, aviso, codigo);
    var parar = AvisoIntent.receptor(contexto, AvisoIntent.PARAR_SOM, aviso, codigo);
    var construtor =
        base(canalDeAlarme(), ler(mensagem.titulo()), ler(mensagem.texto()))
            .setCategory(Notification.CATEGORY_ALARM)
            .setContentIntent(tela)
            .setFullScreenIntent(tela, true)
            .setTimeoutAfter(DEZ_MINUTOS)
            .setDeleteIntent(parar);
    botoes(construtor, aviso, mensagem, MAXIMO_DE_BOTOES - 1);
    construtor.addAction(acao(contexto.getString(R.string.parar_o_som), parar));
    var notificacao = construtor.build();
    notificacao.flags |= Notification.FLAG_INSISTENT;
    publicar(codigo, notificacao);
  }

  /** A mesma notificação volta pelo canal sem som: sair da barra é o que faz o toque parar. */
  @Override
  public void calar() {
    for (var ativa : notificacoes.getActiveNotifications()) {
      var tocando = ativa.getNotification();
      if (!tocando.getChannelId().startsWith(ALARMES)) continue;
      notificacoes.cancel(ativa.getId());
      var quieta =
          Notification.Builder.recoverBuilder(contexto, tocando)
              .setChannelId(DISCRETOS)
              .setFullScreenIntent(null, false)
              .build();
      quieta.flags &= ~Notification.FLAG_INSISTENT;
      publicar(ativa.getId(), quieta);
    }
  }

  /** A notificação fica na barra em silêncio, para o assunto não se perder se o pop-up fechar. */
  private void abrir(Aviso aviso, Mensagem mensagem) {
    var quieto = aviso.em(aviso.passo().orElseThrow(), aviso.quando(), Intensidade.DISCRETO);
    publicar(AvisoIntent.codigo(aviso), notificacao(quieto, mensagem).build());
    contexto.startActivity(AvisoIntent.popUp(contexto, aviso));
  }

  /** Só com a permissão da pessoa e com a tela em uso; bloqueado, vale a notificação. */
  private boolean podeAbrirPopUp() {
    return Settings.canDrawOverlays(contexto)
        && !contexto.getSystemService(KeyguardManager.class).isKeyguardLocked()
        && contexto.getSystemService(PowerManager.class).isInteractive();
  }

  private Notification.Builder notificacao(Aviso aviso, Mensagem mensagem) {
    boolean fica = aviso.item().isPresent() && aviso.intensidade() == Intensidade.DISCRETO;
    var construtor =
        base(canal(aviso.intensidade()), ler(mensagem.titulo()), ler(mensagem.texto()))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(AvisoIntent.telaPrincipal(contexto, destino(aviso)))
            .setAutoCancel(!fica)
            .setOngoing(fica);
    botoes(construtor, aviso, mensagem, MAXIMO_DE_BOTOES);
    return construtor;
  }

  private void botoes(
      Notification.Builder construtor, Aviso aviso, Mensagem mensagem, int quantos) {
    mensagem.respostas().stream()
        .limit(quantos)
        .forEach(
            resposta ->
                construtor.addAction(
                    acao(ler(resposta.rotulo()), AvisoIntent.resposta(contexto, aviso, resposta))));
  }

  @Override
  public void retirar(Id item) {
    notificacoes.cancel(AvisoIntent.codigo(item));
  }

  @Override
  public void retirar(TipoDeAviso tipo) {
    notificacoes.cancel(AvisoIntent.codigo(tipo));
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
                contexto.getString(atual.descanso() ? R.string.descanso : R.string.em_foco),
                contexto.getString(atual.pausada() ? R.string.pausado : R.string.toque_para_voltar))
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
        .setPublicVersion(
            new Notification.Builder(contexto, canal)
                .setSmallIcon(R.drawable.ic_aviso)
                .setColor(contexto.getColor(R.color.azul))
                .setContentTitle(contexto.getString(R.string.nome))
                .setContentText(contexto.getString(R.string.frase_objetivo_esperando))
                .build())
        .setContentTitle(titulo)
        .setContentText(texto)
        .setStyle(new Notification.BigTextStyle().bigText(texto));
  }

  private void publicar(int codigo, Notification notificacao) {
    if (contexto.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
        != PackageManager.PERMISSION_GRANTED) return;
    notificacoes.notify(codigo, notificacao);
  }

  private String canal(Intensidade intensidade) {
    switch (intensidade) {
      case LEMBRETE:
      case POP_UP:
        return LEMBRETES;
      case CONVERSA:
        return CONVERSA;
      default:
        return DISCRETOS;
    }
  }

  private String ler(Texto texto) {
    return Textos.ler(contexto, texto);
  }

  private String destino(Aviso aviso) {
    if (!aviso.juntos().isEmpty()) return "hoje";
    switch (aviso.tipo()) {
      case ITEM:
        return "item/" + aviso.item().orElseThrow() + "/" + aviso.dia().orElseThrow();
      case FIM_DO_FOCO:
      case FIM_DO_DESCANSO:
      case ULTIMA_ETAPA:
        return "foco";
      case RUA_PLANO:
      case RUA_VOLTA:
        return "rua";
      default:
        return "hoje";
    }
  }

  private Notification.Action acao(String nome, PendingIntent alvo) {
    return new Notification.Action.Builder(null, nome, alvo).build();
  }
}
