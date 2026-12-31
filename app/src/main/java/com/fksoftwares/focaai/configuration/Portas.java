package com.fksoftwares.focaai.configuration;

import com.fksoftwares.focaai.application.port.out.*;

/** As portas de saída já ligadas aos adaptadores de um ambiente. */
public final class Portas {
  public TarefaRepositoryPort tarefas;
  public RotinaRepositoryPort rotinas;
  public CompromissoRepositoryPort compromissos;
  public AlarmeRepositoryPort alarmes;
  public SessaoDeFocoRepositoryPort sessoes;
  public DistracaoRepositoryPort distracoes;
  public SaidaRepositoryPort saidas;
  public DesejoRepositoryPort desejos;
  public CompraRepositoryPort compras;
  public HistoricoRepositoryPort historico;
  public DiarioRepositoryPort diario;
  public PreferenciasPort preferencias;
  public RelogioPort relogio;
  public TransacaoPort transacao;
  public AgendadorDeAvisosPort agendador;
  public NotificadorPort notificador;
  public ArquivoPort arquivo;
}
