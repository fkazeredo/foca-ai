package com.fksoftwares.focaai;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static org.junit.Assert.assertFalse;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.Test;

/** As decisões de arquitetura que quebram o build quando alguém as esquece. */
public class ArquiteturaTest {
  private static final String RAIZ = "com.fksoftwares.focaai";
  private static final JavaClasses CODIGO =
      new ClassFileImporter()
          .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
          // O Android compila os testes em uma pasta que o filtro acima não reconhece.
          .withImportOption(local -> !local.contains("UnitTest"))
          .importPackages(RAIZ);

  @Test
  public void oDominioSoConheceJavaEEleMesmo() {
    classes()
        .that()
        .resideInAPackage("..domain..")
        .should()
        .onlyDependOnClassesThat(primitivosOuDe(RAIZ + ".domain..", "java.."))
        .check(CODIGO);
  }

  @Test
  public void aAplicacaoSoConheceODominio() {
    classes()
        .that()
        .resideInAPackage("..application..")
        .should()
        .onlyDependOnClassesThat(
            primitivosOuDe(RAIZ + ".application..", RAIZ + ".domain..", "java.."))
        .check(CODIGO);
  }

  @Test
  public void contextosDoDominioNaoDependemEmCirculo() {
    slices().matching(RAIZ + ".domain.(*)..").should().beFreeOfCycles().check(CODIGO);
  }

  @Test
  public void adaptadoresDeEntradaESaidaNaoSeConhecem() {
    noClasses()
        .that()
        .resideInAPackage("..adapter.in..")
        .should()
        .dependOnClassesThat()
        .resideInAPackage("..adapter.out..")
        .check(CODIGO);
    noClasses()
        .that()
        .resideInAPackage("..adapter.out..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage("..adapter.in..", "..application.usecase..", "..application.port.in..")
        .check(CODIGO);
  }

  @Test
  public void aEntradaFalaComPortasENuncaComOCasoDeUsoConcreto() {
    noClasses()
        .that()
        .resideInAPackage("..adapter..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage("..application.usecase..")
        .check(CODIGO);
    noClasses()
        .that()
        .resideInAPackage("..adapter.in..")
        .should()
        .dependOnClassesThat()
        .resideInAPackage("..application.port.out..")
        .check(CODIGO);
  }

  @Test
  public void useCaseEUseCase() {
    classes()
        .that()
        .haveSimpleNameEndingWith("UseCase")
        .should()
        .resideInAPackage("..application.usecase..")
        .andShould(implementarUmaPortaDeEntrada())
        .check(CODIGO);
  }

  @Test
  public void serviceEServicoDeDominio() {
    classes()
        .that()
        .haveSimpleNameEndingWith("Service")
        .should()
        .resideInAPackage("..domain..")
        .check(CODIGO);
  }

  @Test
  public void portasSaoInterfacesComSufixoEAdaptadoresAsImplementam() {
    classes()
        .that()
        .haveSimpleNameEndingWith("Port")
        .should()
        .beInterfaces()
        .andShould()
        .resideInAPackage("..application.port..")
        .check(CODIGO);
    classes()
        .that()
        .haveSimpleNameEndingWith("Adapter")
        .should()
        .resideInAPackage("..adapter.out..")
        .andShould()
        .dependOnClassesThat()
        .resideInAPackage("..application.port.out..")
        .check(CODIGO);
  }

  @Test
  public void oDominioNaoTemSetters() {
    noMethods()
        .that()
        .areDeclaredInClassesThat()
        .resideInAPackage("..domain..")
        .should()
        .haveNameMatching("set[A-Z].*")
        .check(CODIGO);
  }

  @Test
  public void bancoFicaDentroDaPersistencia() {
    noClasses()
        .that()
        .resideOutsideOfPackage("..adapter.out.persistencia..")
        .should()
        .dependOnClassesThat()
        .resideInAnyPackage("androidx.room..", "androidx.sqlite..")
        .check(
            CODIGO.that(
                DescribedPredicate.not(
                    JavaClass.Predicates.simpleName("FocaAiApplication"))));
  }

  @Test
  public void agendaEAlarmesPermanecemInternos() throws Exception {
    var manifesto = Path.of("src/main/AndroidManifest.xml");
    if (!Files.exists(manifesto)) manifesto = Path.of("app").resolve(manifesto);
    var xml = Files.readString(manifesto);
    for (var permissao : List.of("READ_CALENDAR", "WRITE_CALENDAR", "SET_ALARM", "INTERNET"))
      assertFalse(permissao, xml.contains("permission." + permissao + "\""));
    noClasses()
        .should()
        .dependOnClassesThat()
        .haveNameMatching("android[.]provider[.](AlarmClock|CalendarContract).*")
        .check(CODIGO);
  }

  /** Vetores como byte[] não pertencem a pacote nenhum, mas são da linguagem. */
  private static DescribedPredicate<JavaClass> primitivosOuDe(String... pacotes) {
    return DescribedPredicate.<JavaClass>describe(
            "são primitivos", classe -> classe.getBaseComponentType().isPrimitive())
        .or(JavaClass.Predicates.resideInAnyPackage(pacotes));
  }

  private static ArchCondition<JavaClass> implementarUmaPortaDeEntrada() {
    return new ArchCondition<>("implementar uma porta de entrada") {
      @Override
      public void check(JavaClass classe, ConditionEvents eventos) {
        boolean implementa =
            classe.getRawInterfaces().stream()
                .anyMatch(porta -> porta.getPackageName().endsWith("application.port.in"));
        eventos.add(
            new SimpleConditionEvent(classe, implementa, classe.getName() + " sem porta de entrada"));
      }
    };
  }
}
