package com.fksoftwares.focaai.configuration;

import com.fksoftwares.focaai.application.port.out.*;
import com.fksoftwares.focaai.domain.item.Vocabulario;

/** As portas de saída já ligadas aos adaptadores de um ambiente, e o idioma dele. */
public final class Portas {
  public ItemRepositoryPort itens;
  public RotinaRepositoryPort rotinas;
  public FeriadoRepositoryPort feriados;
  public RemedioEmFaltaRepositoryPort faltas;
  public SobreposicaoRepositoryPort sobreposicoes;
  public SessaoDeFocoRepositoryPort sessoes;
  public DistracaoRepositoryPort distracoes;
  public SaidaRepositoryPort saidas;
  public DecisaoRepositoryPort decisoes;
  public RegraRepositoryPort regras;
  public HistoricoRepositoryPort historico;
  public PlanejadoRepositoryPort planejados;
  public DiarioRepositoryPort diario;
  public PreferenciasPort preferencias;
  public RelogioPort relogio;
  public TransacaoPort transacao;
  public AgendadorDeAvisosPort agendador;
  public NotificadorPort notificador;
  public ArquivoPort arquivo;
  public TextosPort textos;
  public Vocabulario vocabulario;
}
