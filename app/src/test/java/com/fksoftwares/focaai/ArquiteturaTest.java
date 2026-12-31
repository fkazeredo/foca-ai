package com.fksoftwares.focaai;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.Test;

public class ArquiteturaTest {
  @Test
  public void dependenciasApontamParaDentro() {
    var classes = new ClassFileImporter().importPackages("com.fksoftwares.focaai");
    noClasses()
        .that()
        .resideInAPackage("..domain..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage(
            "..application..",
            "..adapter..",
            "..configuration..",
            "android..",
            "androidx..",
            "org.json..")
        .check(classes);
    noClasses()
        .that()
        .resideInAPackage("..application..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage("..adapter..", "..configuration..", "android..", "androidx..")
        .check(classes);
  }

  @Test
  public void uiNaoAcessaRoomNemBanco() {
    var classes = new ClassFileImporter().importPackages("com.fksoftwares.focaai.adapter");
    noClasses()
        .that()
        .resideInAPackage("..adapter.ui..")
        .should()
        .dependOnClassesThat()
        .resideInAPackage("androidx.room..")
        .check(classes);
    noClasses()
        .that()
        .resideInAPackage("..adapter.ui..")
        .should()
        .dependOnClassesThat()
        .haveSimpleNameStartingWith("Banco")
        .check(classes);
  }

  @Test
  public void dominioNaoExpoeSettersNemSerializacao() {
    var classes = new ClassFileImporter().importPackages("com.fksoftwares.focaai.domain");
    com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods()
        .that()
        .arePublic()
        .should()
        .haveNameMatching("set[A-Z].*")
        .check(classes);
    noClasses()
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage("com.google.gson..", "kotlin..")
        .check(classes);
  }

  @Test
  public void agendaEAlarmesPermanecemInternos() throws Exception {
    var manifest = java.nio.file.Path.of("src/main/AndroidManifest.xml");
    if (!java.nio.file.Files.exists(manifest))
      manifest = java.nio.file.Path.of("app").resolve(manifest);
    var xml = java.nio.file.Files.readString(manifest);
    for (String permissao : java.util.List.of("READ_CALENDAR", "WRITE_CALENDAR", "SET_ALARM")) {
      org.junit.Assert.assertFalse(permissao, xml.contains("permission." + permissao));
    }
    var classes = new ClassFileImporter().importPackages("com.fksoftwares.focaai.adapter");
    noClasses()
        .should()
        .dependOnClassesThat()
        .haveFullyQualifiedName("android.provider.AlarmClock")
        .check(classes);
    noClasses()
        .should()
        .dependOnClassesThat()
        .haveNameMatching("android[.]provider[.]CalendarContract.*")
        .check(classes);
  }
}
