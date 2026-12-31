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
}
