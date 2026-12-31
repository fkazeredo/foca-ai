package com.fksoftwares.focaai.adapter.out.relogio;

import android.os.SystemClock;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.domain.foco.Instante;
import java.time.LocalDateTime;

public final class RelogioAndroidAdapter implements RelogioPort {
  @Override
  public LocalDateTime agora() {
    return LocalDateTime.now();
  }

  @Override
  public Instante instante() {
    return new Instante(System.currentTimeMillis(), SystemClock.elapsedRealtime());
  }
}
