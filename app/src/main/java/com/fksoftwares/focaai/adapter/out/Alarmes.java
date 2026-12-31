package com.fksoftwares.focaai.adapter.out;

import android.app.*;
import android.content.*;
import android.media.*;
import android.os.Build;
import com.fksoftwares.focaai.application.*;
import java.time.*;

public final class Alarmes {
  private static final int FLAGS = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

  public static PendingIntent abrir(Context c, String id) {
    var i =
        new Intent()
            .setClassName(c, c.getPackageName() + ".adapter.ui.MainActivity")
            .putExtra("alvo", id)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
    return PendingIntent.getActivity(c, id.hashCode(), i, FLAGS);
  }

  private static PendingIntent acao(
      Context c, String acao, String id, String texto, boolean forte) {
    var i =
        new Intent(acao)
            .setClassName(c, c.getPackageName() + ".adapter.inbound.Receptor")
            .putExtra("id", id)
            .putExtra("texto", texto)
            .putExtra("forte", forte);
    return PendingIntent.getBroadcast(c, id.hashCode(), i, FLAGS);
  }

  public static boolean exato(Context c) {
    return Build.VERSION.SDK_INT < 31
        || c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
  }

  public static void marcar(Context c, long ms, PendingIntent alvo) {
    var am = c.getSystemService(AlarmManager.class);
    try {
      if (exato(c)) {
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, alvo);
        return;
      }
    } catch (SecurityException ignored) {
    }
    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, alvo);
  }

  public static void programar(Context ctx, Caderno c) {
    var am = ctx.getSystemService(AlarmManager.class);
    var p = ctx.getSharedPreferences("avisos", 0);
    int anteriores = p.getInt("quantidade", 0);
    var lista = Alertas.proximos(c, LocalDateTime.now());
    int n = 0;
    for (var a : lista) {
      if (n >= 100) break;
      var i =
          new Intent("avisar" + n)
              .setClassName(ctx, ctx.getPackageName() + ".adapter.inbound.Receptor")
              .putExtra("id", a.id())
              .putExtra("texto", a.texto())
              .putExtra("forte", a.forte());
      marcar(
          ctx,
          a.quando().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
          PendingIntent.getBroadcast(ctx, n, i, FLAGS));
      n++;
    }
    for (int k = n; k < anteriores; k++)
      am.cancel(
          PendingIntent.getBroadcast(
              ctx,
              k,
              new Intent("avisar" + k)
                  .setClassName(ctx, ctx.getPackageName() + ".adapter.inbound.Receptor"),
              FLAGS));
    p.edit().putInt("quantidade", n).apply();
  }

  public static void executar(Context ctx, Caderno c, Intent i) {
    String id = i.getStringExtra("id"), acao = i.getAction();
    if (id == null) return;
    var nm = ctx.getSystemService(NotificationManager.class);
    var item = c.agenda().buscar(id);
    boolean forte = i.getBooleanExtra("forte", false);
    String texto = i.getStringExtra("texto");
    if ("adiar".equals(acao)) {
      nm.cancel(id.hashCode());
      marcar(ctx, System.currentTimeMillis() + 600000, acao(ctx, "soneca", id, texto, forte));
      c.anotar("Adiado", id, 0);
      return;
    }
    if ("concluir".equals(acao)) {
      nm.cancel(id.hashCode());
      if (item != null && item.pendente(LocalDate.now()))
        c.concluir(id, LocalDate.now(), LocalDateTime.now());
      return;
    }
    if (!Alertas.podeAvisar(c, id, LocalDate.now())) return;
    if (!nm.areNotificationsEnabled()) return;
    var canal = new NotificationChannel("alarme", "Alarmes", NotificationManager.IMPORTANCE_HIGH);
    canal.enableVibration(true);
    canal.setSound(
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
        new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
    nm.createNotificationChannel(canal);
    nm.createNotificationChannel(
        new NotificationChannel("lembrete", "Lembretes", NotificationManager.IMPORTANCE_DEFAULT));
    nm.createNotificationChannel(
        new NotificationChannel("rua", "Discretos", NotificationManager.IMPORTANCE_LOW));
    boolean discreto = id.equals("rua") || id.equals("dica");
    var b =
        new Notification.Builder(ctx, discreto ? "rua" : forte ? "alarme" : "lembrete")
            .setVisibility(Notification.VISIBILITY_SECRET)
            .setContentTitle("Foca Aí")
            .setContentText(
                discreto || c.opcao("privado", "1").equals("1")
                    ? "Confira seu planejamento"
                    : texto)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentIntent(abrir(ctx, id))
            .setAutoCancel(true)
            .setTimeoutAfter(forte ? 90000 : 3600000)
            .addAction(
                new Notification.Action.Builder(
                        null, "Adiar 10 min", acao(ctx, "adiar", id, texto, forte))
                    .build());
    if (item != null)
      b.addAction(
          new Notification.Action.Builder(null, "Concluir", acao(ctx, "concluir", id, texto, forte))
              .build());
    if (discreto)
      b.addAction(new Notification.Action.Builder(null, "Um minuto", abrir(ctx, "pausa")).build());
    var n = b.build();
    if (forte) n.flags |= Notification.FLAG_INSISTENT;
    if (Build.VERSION.SDK_INT < 33
        || ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
            == android.content.pm.PackageManager.PERMISSION_GRANTED) nm.notify(id.hashCode(), n);
    c.anotar("Aviso", id, 0);
  }
}
