package pe.saly.architecture;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.GeneralCodingRules;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reglas de clean code de {@code core} que se comprueban con ArchUnit (STD-BEQ-12 y 13 del catálogo de la ruta), para
 * cualquier paquete raíz, con la misma convención de capacidades que {@link CoreArchitecture}.
 *
 * <p>A diferencia de {@link CoreArchitecture}, por ahora solo informan: {@code CleanCodeArchitectureTest} las prueba
 * con ejemplos y las aplica al código principal sin hacer fallar el build.
 */
public final class CleanCodeArchitecture {

    private CleanCodeArchitecture() {}

    /** Las reglas, en orden, por nombre. */
    public static Map<String, ArchRule> rules(String root) {
        Map<String, ArchRule> rules = new LinkedHashMap<>();
        // STD-BEQ-12: @Inject (jakarta o javax), @Autowired o @Resource sobre un campo.
        rules.put(
                "inyeccion_por_constructor",
                GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION.as(
                        "STD-BEQ-12: ninguna clase usa @Inject sobre un campo; las dependencias llegan por constructor"));
        // STD-BEQ-13: shared cuenta como una porción más; las clases directamente en la raíz no son de ninguna.
        rules.put(
                "capacidades_sin_ciclos",
                slices().matching(root + ".(*)..")
                        .should()
                        .beFreeOfCycles()
                        .as("STD-BEQ-13: no hay ciclos de dependencias entre capacidades"));
        rules.put(
                "puertos_de_salida_implementados_en_infrastructure",
                classes()
                        .that()
                        .implement(outPort(root))
                        .and(not(outPort(root)))
                        .should()
                        .resideInAPackage(root + ".*.infrastructure..")
                        .as("STD-BEQ-13: solo infrastructure implementa los puertos de salida de application"));
        return rules;
    }

    private static com.tngtech.archunit.base.DescribedPredicate<JavaClass> outPort(String root) {
        return resideInAPackage(root + ".*.application.port.out..").as("un puerto de salida");
    }
}
