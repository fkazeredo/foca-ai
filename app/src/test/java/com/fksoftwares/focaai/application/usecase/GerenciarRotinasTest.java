package com.fksoftwares.focaai.application.usecase;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.fksoftwares.focaai.application.port.in.ItemDaRotina;
import com.fksoftwares.focaai.domain.item.Item;
import com.fksoftwares.focaai.domain.item.PlanoDeItem;
import com.fksoftwares.focaai.domain.item.Quando;
import com.fksoftwares.focaai.domain.item.TipoDeItem;
import com.fksoftwares.focaai.domain.shared.Id;
import com.fksoftwares.focaai.domain.shared.Recorrencia;
import com.fksoftwares.focaai.domain.shared.Titulo;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Test;

public class GerenciarRotinasTest {
  private final Cenario cenario = new Cenario();

  private PlanoDeItem dormir(int hora) {
    return PlanoDeItem.de(TipoDeItem.SONO, new Titulo("Dormir"))
        .quando(Quando.em(cenario.agora.toLocalDate(), LocalTime.of(hora, 0)));
  }

  private List<Item> itensDa(Id rotina) {
    return cenario.app.itens.listar().stream()
        .filter(item -> item.plano().rotina().equals(Optional.of(rotina)))
        .collect(Collectors.toList());
  }

  private LocalTime horaDe(Id rotina) {
    var itens = itensDa(rotina);
    assertEquals(1, itens.size());
    return itens.get(0).plano().quando().hora().orElseThrow();
  }

  @Test
  public void mudarOuExcluirADuplicataNaoMexeNaOriginal() {
    var rotinas = cenario.app.rotinas;
    var semana =
        rotinas.salvar(
            null,
            new Titulo("Semana"),
            Recorrencia.diasUteis(),
            List.of(new ItemDaRotina(null, dormir(22))));
    var plano = itensDa(semana).get(0).plano();
    var sexta =
        rotinas.salvar(
            null,
            new Titulo("Sexta"),
            Recorrencia.nosDias(Set.of(DayOfWeek.FRIDAY)),
            List.of(new ItemDaRotina(null, plano)));
    rotinas.salvar(
        sexta,
        new Titulo("Sexta"),
        Recorrencia.nosDias(Set.of(DayOfWeek.FRIDAY)),
        List.of(new ItemDaRotina(itensDa(sexta).get(0).id(), dormir(23))));
    assertEquals(LocalTime.of(22, 0), horaDe(semana));
    assertEquals(LocalTime.of(23, 0), horaDe(sexta));
    rotinas.excluir(sexta);
    assertEquals(LocalTime.of(22, 0), horaDe(semana));
    assertTrue(itensDa(sexta).isEmpty());
  }
}
