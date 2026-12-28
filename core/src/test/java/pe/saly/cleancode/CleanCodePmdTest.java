package pe.saly.cleancode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.sourceforge.pmd.PMDConfiguration;
import net.sourceforge.pmd.PmdAnalysis;
import net.sourceforge.pmd.cpd.CPDConfiguration;
import net.sourceforge.pmd.cpd.CpdAnalysis;
import net.sourceforge.pmd.cpd.Match;
import net.sourceforge.pmd.lang.LanguageRegistry;
import net.sourceforge.pmd.lang.document.FileId;
import net.sourceforge.pmd.lang.rule.RuleSetLoader;
import net.sourceforge.pmd.reporting.Report;
import net.sourceforge.pmd.reporting.RuleViolation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Las reglas de PMD y CPD de clean code (STD-BEQ-09, 10 y 11), probadas con código de ejemplo: en cada límite, un
 * caso justo en el límite que pasa y uno que lo pasa por uno y rompe solo su regla. Usa el mismo ruleset y el mismo
 * mínimo de tokens que el plugin de core/pom.xml (llegan como propiedades de surefire).
 */
class CleanCodePmdTest {

    private static final String RULESET = System.getProperty("saly.pmd.ruleset", "config/pmd/saly-clean-code.xml");
    private static final int CPD_MINIMUM_TOKENS = Integer.parseInt(System.getProperty("saly.cpd.minimumTokens", "100"));

    private static final String METHOD_LINES = "MetodoDeHasta30Lineas";
    private static final String CLASS_LINES = "ClaseDeHasta300Lineas";
    private static final String COMPLEXITY = "CyclomaticComplexity";
    private static final String PARAMETERS = "ExcessiveParameterList";
    private static final String EMPTY_CATCH = "EmptyCatchBlock";
    private static final String GENERIC_CATCH = "SinCatchGenericoFueraDelMapeador";
    private static final String PRINT_STACK_TRACE = "AvoidPrintStackTrace";
    private static final String SYSTEM_PRINTLN = "SystemPrintln";

    private static final String APPLICATION = "pe.saly.core.sales.application";
    private static final String INFRASTRUCTURE = "pe.saly.core.shared.infrastructure";

    /** Name, source and the only rules it may break (empty: it passes). */
    static Stream<Arguments> cases() {
        return Stream.of(
                Arguments.of("metodo_de_30_lineas", inClass(APPLICATION, method(30)), Set.of()),
                Arguments.of(
                        "metodo_anotado_de_30_lineas", inClass(APPLICATION, "@Deprecated\n" + method(30)), Set.of()),
                Arguments.of("metodo_de_31_lineas", inClass(APPLICATION, method(31)), Set.of(METHOD_LINES)),
                Arguments.of("constructor_de_31_lineas", inClass(APPLICATION, constructor(31)), Set.of(METHOD_LINES)),
                Arguments.of("clase_de_300_lineas", classOfLines(300), Set.of()),
                Arguments.of("clase_de_301_lineas", classOfLines(301), Set.of(CLASS_LINES)),
                Arguments.of("complejidad_10", inClass(APPLICATION, complexity(10)), Set.of()),
                Arguments.of("complejidad_11", inClass(APPLICATION, complexity(11)), Set.of(COMPLEXITY)),
                Arguments.of("4_parametros", inClass(APPLICATION, parameters(4)), Set.of()),
                Arguments.of("5_parametros", inClass(APPLICATION, parameters(5)), Set.of(PARAMETERS)),
                Arguments.of(
                        "catch_vacio", inClass(APPLICATION, catching("java.io.IOException", "")), Set.of(EMPTY_CATCH)),
                Arguments.of(
                        "catch_especifico",
                        inClass(APPLICATION, catching("java.io.IOException", "return -1;")),
                        Set.of()),
                Arguments.of(
                        "catch_exception_en_application",
                        inClass(APPLICATION, catching("Exception", "return -1;")),
                        Set.of(GENERIC_CATCH)),
                Arguments.of(
                        "catch_throwable_en_application",
                        inClass(APPLICATION, catching("Throwable", "return -1;")),
                        Set.of(GENERIC_CATCH)),
                Arguments.of(
                        "catch_multiple_con_exception",
                        inClass(APPLICATION, catching("java.io.IOException | Exception", "return -1;")),
                        Set.of(GENERIC_CATCH)),
                Arguments.of(
                        "catch_exception_en_infrastructure_sin_mapeador",
                        inClass(INFRASTRUCTURE, catching("Exception", "return -1;")),
                        Set.of(GENERIC_CATCH)),
                Arguments.of(
                        "catch_exception_en_mapeador_de_infrastructure",
                        exceptionMapper(INFRASTRUCTURE, catching("Exception", "return -1;")),
                        Set.of()),
                Arguments.of(
                        "catch_throwable_en_server_exception_mapper_de_infrastructure",
                        serverExceptionMapper(INFRASTRUCTURE, catching("Throwable", "return -1;")),
                        Set.of()),
                Arguments.of(
                        "catch_exception_en_mapeador_fuera_de_infrastructure",
                        exceptionMapper(APPLICATION, catching("Exception", "return -1;")),
                        Set.of(GENERIC_CATCH)),
                Arguments.of(
                        "print_stack_trace",
                        inClass(APPLICATION, catching("java.io.IOException", "e.printStackTrace(); return -1;")),
                        Set.of(PRINT_STACK_TRACE)),
                Arguments.of(
                        "system_out",
                        inClass(APPLICATION, "void m() { System.out.println(\"x\"); }"),
                        Set.of(SYSTEM_PRINTLN)),
                Arguments.of(
                        "system_err",
                        inClass(APPLICATION, "void m() { System.err.println(\"x\"); }"),
                        Set.of(SYSTEM_PRINTLN)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void eachCaseBreaksOnlyItsRule(String name, String source, Set<String> expected) {
        Set<String> broken = pmdRulesBrokenBy(source);
        System.out.println("CLEAN_PMD_CASE:" + name + ":" + (broken.isEmpty() ? "PASS" : String.join(",", broken)));
        assertEquals(new TreeSet<>(expected), broken, name);
    }

    @Test
    void everyRuleOfTheRulesetHasAFailingCase() {
        Set<String> rules = new RuleSetLoader()
                .loadFromResource(RULESET).getRules().stream()
                        .map(rule -> rule.getName())
                        .collect(Collectors.toCollection(TreeSet::new));
        Set<String> failing = new TreeSet<>();
        cases().forEach(args -> {
            @SuppressWarnings("unchecked")
            Set<String> expected = (Set<String>) args.get()[2];
            failing.addAll(expected);
        });
        assertEquals(rules, failing);
    }

    @Test
    void cpdUsesTheCatalogThresholdOf100Tokens() {
        assertEquals(100, CPD_MINIMUM_TOKENS);
    }

    @Test
    void cpdFindsADuplicatedBlockAndNotDistinctCode() {
        String block = IntStream.range(0, 20)
                .mapToObj(i -> "total = total + values[" + i + "] * " + (i + 1) + ";")
                .collect(Collectors.joining("\n"));
        String duplicated = "int sum(int[] values) { int total = 0;\n" + block + "\nreturn total; }";
        List<Match> found = cpdMatches(
                inClass(APPLICATION, duplicated).replace("class Sample", "class First"),
                inClass(APPLICATION, duplicated).replace("class Sample", "class Second"));
        System.out.println("CLEAN_CPD_CASE:duplicado:" + found.size());
        assertFalse(found.isEmpty());
        assertTrue(found.get(0).getTokenCount() >= CPD_MINIMUM_TOKENS);

        List<Match> none = cpdMatches(
                inClass(APPLICATION, method(30)).replace("class Sample", "class First"),
                inClass(APPLICATION, complexity(10)).replace("class Sample", "class Second"));
        System.out.println("CLEAN_CPD_CASE:distinto:" + none.size());
        assertTrue(none.isEmpty(), none.toString());
    }

    // --- PMD and CPD ---

    private static Set<String> pmdRulesBrokenBy(String source) {
        assertTrue(Files.isRegularFile(Path.of(RULESET)), RULESET);
        PMDConfiguration config = new PMDConfiguration();
        config.setDefaultLanguageVersion(LanguageRegistry.PMD.getLanguageVersionById("java", "21"));
        config.setIgnoreIncrementalAnalysis(true);
        config.addRuleSet(RULESET);
        try (PmdAnalysis pmd = PmdAnalysis.create(config)) {
            pmd.files().addSourceFile(FileId.fromPathLikeString("Sample.java"), source);
            Report report = pmd.performAnalysisAndCollectReport();
            assertTrue(
                    report.getProcessingErrors().isEmpty(),
                    report.getProcessingErrors().toString());
            assertTrue(
                    report.getConfigurationErrors().isEmpty(),
                    report.getConfigurationErrors().toString());
            return report.getViolations().stream()
                    .map(RuleViolation::getRule)
                    .map(rule -> rule.getName())
                    .collect(Collectors.toCollection(TreeSet::new));
        }
    }

    private static List<Match> cpdMatches(String first, String second) {
        CPDConfiguration config = new CPDConfiguration();
        config.setMinimumTileSize(CPD_MINIMUM_TOKENS);
        config.setOnlyRecognizeLanguage(config.getLanguageRegistry().getLanguageById("java"));
        List<Match> matches = new ArrayList<>();
        try (CpdAnalysis cpd = CpdAnalysis.create(config)) {
            cpd.files().addSourceFile(FileId.fromPathLikeString("First.java"), first);
            cpd.files().addSourceFile(FileId.fromPathLikeString("Second.java"), second);
            cpd.performAnalysis(report -> matches.addAll(report.getMatches()));
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        return matches;
    }

    // --- Example sources: each line of a generated member is one source line ---

    private static String inClass(String pkg, String member) {
        return "package " + pkg + ";\n\nclass Sample {\n    int x;\n\n" + member + "\n}\n";
    }

    private static String exceptionMapper(String pkg, String member) {
        return "package " + pkg + ";\n\nimport jakarta.ws.rs.ext.ExceptionMapper;\n\n"
                + "class Sample implements ExceptionMapper<Exception> {\n" + member + "\n}\n";
    }

    private static String serverExceptionMapper(String pkg, String member) {
        return "package " + pkg + ";\n\nimport org.jboss.resteasy.reactive.server.ServerExceptionMapper;\n\n"
                + "class Sample {\n    @ServerExceptionMapper\n    Object map(RuntimeException e) { return e; }\n\n"
                + member + "\n}\n";
    }

    /** A method of exactly {@code lines} lines. */
    private static String method(int lines) {
        return "void m() {\n" + repeat(lines - 2, i -> "    x++;") + "\n}";
    }

    /** A constructor of exactly {@code lines} lines. */
    private static String constructor(int lines) {
        return "Sample() {\n" + repeat(lines - 2, i -> "    x++;") + "\n}";
    }

    /** A class of exactly {@code lines} lines (from its declaration to its closing brace). */
    private static String classOfLines(int lines) {
        return "package " + APPLICATION + ";\n\nclass Sample {\n" + repeat(lines - 2, i -> "    int f" + i + ";")
                + "\n}\n";
    }

    /** A short method with cyclomatic complexity {@code value}: 1 plus one per if. */
    private static String complexity(int value) {
        return "void m(int a) {\n" + repeat(value - 1, i -> "    if (a == " + i + ") { x++; }") + "\n}";
    }

    private static String parameters(int count) {
        return "int m(" + IntStream.range(0, count).mapToObj(i -> "int p" + i).collect(Collectors.joining(", "))
                + ") { return 0; }";
    }

    private static String catching(String type, String body) {
        return "int read() throws java.io.IOException { return 0; }\n\n"
                + "int m() {\n    try {\n        return read();\n    } catch (" + type + " e) {\n        " + body
                + "\n    }\n}";
    }

    private static String repeat(int count, java.util.function.IntFunction<String> line) {
        return IntStream.range(0, count).mapToObj(line).collect(Collectors.joining("\n"));
    }
}
