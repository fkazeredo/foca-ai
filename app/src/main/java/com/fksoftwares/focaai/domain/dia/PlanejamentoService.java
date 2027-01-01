package com.fksoftwares.focaai.domain.dia;

import com.fksoftwares.focaai.domain.historico.Planejado;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.rotina.Rotinas;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Tira a fotografia do plano de um dia, para o que mudar depois não alterar o passado. */
public final class PlanejamentoService {
  public List<Planejado> doDia(Dia dia, Rotinas rotinas) {
    return dia.itens().stream()
        .filter(item -> item.tipo() != TipoDeItem.DESEJO && !item.tipo().ficaGuardado())
        .filter(PlanejamentoService::eraDesteDia)
        .map(item -> planejado(item, rotinas))
        .collect(Collectors.toList());
  }

  /** O que ficou de outro dia e foi feito neste continua no plano do dia em que estava. */
  private static boolean eraDesteDia(ItemDoDia item) {
    var plano = item.item().plano();
    return plano.repete() || plano.quando().dia().equals(Optional.of(item.dia()));
  }

  private Planejado planejado(ItemDoDia item, Rotinas rotinas) {
    var plano = item.item().plano();
    return new Planejado(
        item.dia(),
        item.id(),
        item.titulo(),
        item.tipo().name(),
        plano.rotina().flatMap(rotinas::buscar).map(rotina -> rotina.nome().texto()).orElse(""),
        plano.quando().momento(item.dia()).orElse(null),
        plano.detalhes().minutos(),
        plano.repete());
  }
}
