package com.fksoftwares.focaai.adapter.out.aviso;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import com.fksoftwares.focaai.adapter.shared.AvisoIntent;
import com.fksoftwares.focaai.application.port.out.AgendadorDeAvisosPort;
import com.fksoftwares.focaai.domain.aviso.Aviso;
import com.fksoftwares.focaai.domain.aviso.Intensidade;
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/** Programa no relógio do Android. Os mais próximos bastam: cada entrega refaz a programação. */
public final class AgendadorAndroidAdapter implements AgendadorDeAvisosPort {
  private static final int VAGAS = 40;
  private static final int PRIMEIRA_SONECA = 1000;
  private static final int VAGAS_DE_SONECA = 1000;
  private final Context contexto;
  private final AlarmManager relogio;

  public AgendadorAndroidAdapter(Context contexto) {
    this.contexto = contexto;
    this.relogio = contexto.getSystemService(AlarmManager.class);
  }

  @Override
  public void reprogramar(List<Aviso> avisos) {
    for (int vaga = 0; vaga < VAGAS; vaga++)
      if (vaga < avisos.size())
        marcar(avisos.get(vaga), pendente(AvisoIntent.ENTREGAR, avisos.get(vaga), vaga));
      else relogio.cancel(pendente(AvisoIntent.ENTREGAR, vazio(), vaga));
    atualizarWidget();
  }

  @Override
  public void adiar(Aviso aviso) {
    int vaga = PRIMEIRA_SONECA + Math.floorMod(AvisoIntent.codigo(aviso), VAGAS_DE_SONECA);
    marcar(aviso, pendente(AvisoIntent.SONECA, aviso, vaga));
  }

  private void marcar(Aviso aviso, PendingIntent alvo) {
    long quando = aviso.quando().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    if (!podeSerExato(relogio)) {
      relogio.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, alvo);
    } else if (aviso.intensidade() == Intensidade.ALARME) {
      var abrir = AvisoIntent.telaPrincipal(contexto, "hoje");
      relogio.setAlarmClock(new AlarmManager.AlarmClockInfo(quando, abrir), alvo);
    } else {
      relogio.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, quando, alvo);
    }
  }

  private PendingIntent pendente(String acao, Aviso aviso, int vaga) {
    return AvisoIntent.receptor(contexto, acao, aviso, vaga);
  }

  private Aviso vazio() {
    return new Aviso(TipoDeAviso.DICA, null, "", LocalDateTime.MIN, Intensidade.DISCRETO);
  }

  private void atualizarWidget() {
    var widget =
        new ComponentName(
            contexto.getPackageName(), "com.fksoftwares.focaai.adapter.in.widget.AgoraWidget");
    var ids = AppWidgetManager.getInstance(contexto).getAppWidgetIds(widget);
    if (ids.length == 0) return;
    contexto.sendBroadcast(
        new Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
            .setComponent(widget)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids));
  }

  private static boolean podeSerExato(AlarmManager relogio) {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || relogio.canScheduleExactAlarms();
  }
}
