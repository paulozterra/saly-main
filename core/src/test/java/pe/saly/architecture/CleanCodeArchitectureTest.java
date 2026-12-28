package pe.saly.architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import java.net.URISyntaxException;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Las reglas de {@link CleanCodeArchitecture} (STD-BEQ-12 y 13), probadas con ejemplos que viven solo en las pruebas
 * ({@code pe.saly.cleanfixture}): uno correcto que pasa y uno malo por regla que solo rompe esa regla.
 *
 * <p>En el código principal de {@code core} solo informan: cada regla escribe {@code CLEAN_CORE:<regla>:PASS} o
 * {@code CLEAN_CORE:<regla>:REPORT:<n>} con sus hallazgos, y la prueba no falla por ellos.
 */
class CleanCodeArchitectureTest {

    private static final String FIXTURES = "pe.saly.cleanfixture";
    private static final String CORE = "pe.saly.core";

    static Stream<Arguments> badCases() {
        return Stream.of(
                Arguments.of("fieldinject", "inyeccion_por_constructor"),
                Arguments.of("cycle", "capacidades_sin_ciclos"),
                Arguments.of("portimpl", "puertos_de_salida_implementados_en_infrastructure"));
    }

    private static JavaClasses fixture(String name) {
        return new ClassFileImporter().importPackages(FIXTURES + "." + name);
    }

    @Test
    void theCorrectExamplePassesEveryRuleAndEveryRuleFindsClasses() {
        JavaClasses classes = fixture("ok");
        for (Map.Entry<String, ArchRule> rule :
                CleanCodeArchitecture.rules(FIXTURES + ".ok").entrySet()) {
            EvaluationResult result = rule.getValue().allowEmptyShould(false).evaluate(classes);
            System.out.println("CLEAN_GOOD:" + rule.getKey() + ":" + (result.hasViolation() ? "FAIL" : "PASS"));
            assertFalse(result.hasViolation(), rule.getKey() + " " + result.getFailureReport());
        }
    }

    @ParameterizedTest(name = "{0} rompe {1}")
    @MethodSource("badCases")
    void eachBadExampleFailsItsRuleOnly(String name, String expectedRule) {
        JavaClasses classes = fixture(name);
        Map<String, ArchRule> rules = CleanCodeArchitecture.rules(FIXTURES + "." + name);
        Set<String> failed = new TreeSet<>();
        for (Map.Entry<String, ArchRule> rule : rules.entrySet()) {
            boolean target = rule.getKey().equals(expectedRule);
            EvaluationResult result = rule.getValue().allowEmptyShould(!target).evaluate(classes);
            if (result.hasViolation()) {
                failed.add(rule.getKey());
                if (target) {
                    String first = result.getFailureReport().getDetails().get(0);
                    System.out.println("CLEAN_BAD:" + expectedRule + ":" + name + ":FAILS_AS_EXPECTED:" + first);
                }
            }
        }
        assertEquals(Set.of(expectedRule), failed, name);
    }

    @Test
    void everyRuleHasAGoodAndABadCase() {
        Set<String> withBad = new TreeSet<>();
        badCases().forEach(args -> withBad.add((String) args.get()[1]));
        assertEquals(new TreeSet<>(CleanCodeArchitecture.rules(FIXTURES + ".ok").keySet()), withBad);
    }

    /** Report only: a finding in the main code is printed, never a failure (the rules start without blocking). */
    @Test
    void theCoreMainCodeIsReported() throws URISyntaxException {
        JavaClasses classes = ArchitectureTest.mainCode();
        assertFalse(classes.isEmpty());
        for (Map.Entry<String, ArchRule> rule :
                CleanCodeArchitecture.rules(CORE).entrySet()) {
            EvaluationResult result = rule.getValue().allowEmptyShould(true).evaluate(classes);
            if (!result.hasViolation()) {
                System.out.println("CLEAN_CORE:" + rule.getKey() + ":PASS");
                continue;
            }
            var details = result.getFailureReport().getDetails();
            System.out.println("CLEAN_CORE:" + rule.getKey() + ":REPORT:" + details.size());
            details.forEach(detail -> System.out.println("CLEAN_CORE_FINDING:" + rule.getKey() + ":" + detail));
        }
    }
}
