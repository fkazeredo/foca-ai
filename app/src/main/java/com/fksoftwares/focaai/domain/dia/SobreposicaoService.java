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

/** Encontra o que bate na mesma hora, fica perto demais ou está no dia duas vezes. */
public final class SobreposicaoService {
  private static final int MINUTOS_PERTO = 15;

  /** Mais longe do que isto, o mesmo nome em duas rotinas costuma ser outra vez, e não repetição. */
  private static final int MINUTOS_DE_UMA_REPETICAO = 180;

  /** Tomam segundos ou só avisam: cabem no meio de qualquer coisa. */
  private static final Set<TipoDeItem> NAO_ATRAPALHAM =
      EnumSet.of(
          TipoDeItem.REMEDIO,
          TipoDeItem.CUIDADO,
          TipoDeItem.HIGIENE,
          TipoDeItem.PET,
          TipoDeItem.CONTA,
          TipoDeItem.DATA_ESPECIAL,
          TipoDeItem.ESPERANDO,
          TipoDeItem.DESEJO);

  /** Feitos no meio do expediente, não disputam a hora com ele. */
  private static final Set<TipoDeItem> CABEM_EM_UM_MARCO =
      EnumSet.of(TipoDeItem.TAREFA, TipoDeItem.LEMBRETE, TipoDeItem.REFEICAO);

  /** @param aceitas as chaves do que a pessoa já disse que está certo assim */
  public List<Sobreposicao> encontrar(Collection<ItemDoDia> itens, Set<String> aceitas) {
    var emOrdem =
        itens.stream()
            .filter(item -> item.aberto() && item.comeca().isPresent())
            .sorted(
                Comparator.comparing(ItemDoDia::inicio)
                    .thenComparing(ItemDoDia::ocupaAte, Comparator.reverseOrder())
                    .thenComparing(item -> item.id().valor()))
            .collect(Collectors.toList());
    var encontradas = new ArrayList<Sobreposicao>();
    for (int i = 0; i < emOrdem.size(); i++)
      for (int j = i + 1; j < emOrdem.size(); j++) {
        var par = new Sobreposicao(emOrdem.get(i), emOrdem.get(j));
        if ((repete(par) || atrapalha(par)) && !aceitas.contains(par.chave()))
          encontradas.add(par);
      }
    return encontradas;
  }

  private static boolean repete(Sobreposicao par) {
    return par.repetido() && distancia(par) <= MINUTOS_DE_UMA_REPETICAO;
  }

  private static long distancia(Sobreposicao par) {
    return Duration.between(par.primeiro().inicio(), par.segundo().inicio()).toMinutes();
  }

  /**
   * Dentro de uma rotina, a pessoa montou a sequência: o que vem logo depois, ou acontece durante,
   * é de propósito.
   */
  private boolean atrapalha(Sobreposicao par) {
    var um = par.primeiro();
    var outro = par.segundo();
    if (NAO_ATRAPALHAM.contains(um.tipo()) || NAO_ATRAPALHAM.contains(outro.tipo())) return false;
    if (um.id().equals(outro.id()) || um.esperaPor(outro) || outro.esperaPor(um)) return false;
    if (par.umDentroDoOutro()
        && um.tipo() == TipoDeItem.MARCO
        && CABEM_EM_UM_MARCO.contains(outro.tipo())) return false;
    if (!par.juntos()
        && Duration.between(um.ocupaAte(), outro.inicio()).toMinutes() >= MINUTOS_PERTO)
      return false;
    boolean mesmaRotina = par.mesmaRotina() && um.plano().rotina().isPresent();
    return !mesmaRotina || (par.juntos() && !par.umDentroDoOutro());
  }
}
