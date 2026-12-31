package com.fksoftwares.focaai.configuration;

import android.app.Application;
import android.os.*;
import com.fksoftwares.focaai.adapter.out.*;
import com.fksoftwares.focaai.application.*;
import com.fksoftwares.focaai.application.port.out.Repositorio;
import com.google.gson.Gson;
import java.util.concurrent.*;

public final class App extends Application {
  public Caderno estado;
  private Repositorio banco;
  private final ExecutorService io = Executors.newSingleThreadExecutor();
  public final Handler main = new Handler(Looper.getMainLooper());
  private final java.util.List<Runnable> fila = new java.util.ArrayList<>();

  @Override
  public void onCreate() {
    super.onCreate();
    banco = Banco.abrir(this);
    io.execute(
        () -> {
          var c = banco.ler();
          main.post(
              () -> {
                estado = c;
                for (var r : fila) r.run();
                fila.clear();
              });
        });
  }

  public void pronto(Runnable r) {
    if (estado != null) r.run();
    else fila.add(r);
  }

  public void salvar() {
    salvar(() -> {});
  }

  public void salvar(Runnable fim) {
    estado.sincronizar(System.currentTimeMillis(), SystemClock.elapsedRealtime(), false);
    var g = new Gson();
    String copia = g.toJson(estado);
    io.execute(
        () -> {
          try {
            banco.salvar(g.fromJson(copia, Caderno.class));
          } finally {
            main.post(fim);
          }
        });
    Alarmes.programar(this, estado);
  }
}
