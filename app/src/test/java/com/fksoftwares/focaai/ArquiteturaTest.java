package com.fksoftwares.focaai;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import org.junit.Test;

public class ArquiteturaTest {
    @Test public void dependenciasApontamParaDentro() {
        var classes = new ClassFileImporter().importPackages("com.fksoftwares.focaai");
        noClasses().that().resideInAPackage("..domain..").should().dependOnClassesThat()
            .resideInAnyPackage("..application..","..adapter..","..configuration..","android..","androidx..","org.json..").check(classes);
        noClasses().that().resideInAPackage("..application..").should().dependOnClassesThat()
            .resideInAnyPackage("..adapter..","..configuration..","android..","androidx..").check(classes);
    }
}
