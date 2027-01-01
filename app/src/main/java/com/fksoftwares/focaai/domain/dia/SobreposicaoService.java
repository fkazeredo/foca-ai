package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.item.TipoDeItem;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Encontra o que bate na mesma hora ou fica perto demais. */
public final class SobreposicaoService {
  private static final int MINUTOS_PERTO = 15;

  /** Tomam segundos ou só avisam: cabem no meio de qualquer coisa. */
  private static final Set<TipoDeItem> NAO_ATRAPALHAM =
      EnumSet.of(
          TipoDeItem.REMEDIO,
          TipoDeItem.CUIDADO,
          TipoDeItem.CONTA,
          TipoDeItem.DATA_ESPECIAL,
          TipoDeItem.ESPERANDO,
          TipoDeItem.DESEJO);

  /** Feitos no meio do expediente, não disputam a hora com ele. */
  private static final Set<TipoDeItem> CABEM_EM_UM_MARCO =
      EnumSet.of(TipoDeItem.TAREFA, TipoDeItem.LEMBRETE);

  /** @param aceitas as chaves do que a pessoa já disse que está certo assim */
  public List<Sobreposicao> encontrar(Collection<ItemDoDia> itens, Set<String> aceitas) {
    var emOrdem =
        itens.stream()
            .filter(item -> item.aberto() && item.comeca().isPresent())
            .filter(item -> !NAO_ATRAPALHAM.contains(item.tipo()))
            .sorted(
                Comparator.comparing(ItemDoDia::inicio)
                    .thenComparing(ItemDoDia::ocupaAte, Comparator.reverseOrder())
                    .thenComparing(item -> item.id().valor()))
            .collect(Collectors.toList());
    var encontradas = new ArrayList<Sobreposicao>();
    for (int i = 0; i < emOrdem.size(); i++)
      for (int j = i + 1; j < emOrdem.size(); j++) {
        var par = new Sobreposicao(emOrdem.get(i), emOrdem.get(j));
        if (atrapalha(par) && !aceitas.contains(par.chave())) encontradas.add(par);
      }
    return encontradas;
  }

  /**
   * Dentro de uma rotina, a pessoa montou a sequência: o que vem logo depois, ou acontece durante,
   * é de propósito.
   */
  private boolean atrapalha(Sobreposicao par) {
    var um = par.primeiro();
    var outro = par.segundo();
    if (um.id().equals(outro.id()) || um.esperaPor(outro) || outro.esperaPor(um)) return false;
    if (par.umDentroDoOutro()
        && um.tipo() == TipoDeItem.MARCO
        && CABEM_EM_UM_MARCO.contains(outro.tipo())) return false;
    if (!par.juntos()
        && Duration.between(um.ocupaAte(), outro.inicio()).toMinutes() >= MINUTOS_PERTO)
      return false;
    var rotina = um.item().plano().rotina();
    boolean mesmaRotina = rotina.isPresent() && rotina.equals(outro.item().plano().rotina());
    return !mesmaRotina || (par.juntos() && !par.umDentroDoOutro());
  }
}
