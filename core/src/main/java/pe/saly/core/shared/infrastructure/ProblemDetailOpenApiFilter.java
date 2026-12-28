package pe.saly.core.shared.infrastructure;

import io.quarkus.smallrye.openapi.OpenApiFilter;
import java.util.List;
import java.util.Map;
import org.eclipse.microprofile.openapi.OASFactory;
import org.eclipse.microprofile.openapi.OASFilter;
import org.eclipse.microprofile.openapi.models.OpenAPI;
import org.eclipse.microprofile.openapi.models.Operation;
import org.eclipse.microprofile.openapi.models.media.Schema;

/**
 * El contrato declara el formato de errores: el esquema {@code ProblemDetail} y, en cada operación, la respuesta
 * {@code default} en {@code application/problem+json} (CHG-1131). Así una operación nueva lo trae sin anotarla.
 */
@OpenApiFilter(OpenApiFilter.RunStage.BUILD)
public class ProblemDetailOpenApiFilter implements OASFilter {

    static final String SCHEMA = "ProblemDetail";

    @Override
    public void filterOpenAPI(OpenAPI openApi) {
        if (openApi.getComponents() == null) {
            openApi.setComponents(OASFactory.createComponents());
        }
        openApi.getComponents().addSchema(SCHEMA, schema());
        if (openApi.getPaths() != null) {
            openApi.getPaths().getPathItems().values().stream()
                    .flatMap(item -> item.getOperations().values().stream())
                    .forEach(ProblemDetailOpenApiFilter::addDefaultResponse);
        }
    }

    private static void addDefaultResponse(Operation operation) {
        var media =
                OASFactory.createMediaType().schema(OASFactory.createSchema().ref(SCHEMA));
        var response = OASFactory.createAPIResponse()
                .description("Error en formato ProblemDetail (RFC 9457)")
                .content(OASFactory.createContent().addMediaType(ProblemDetail.MEDIA_TYPE, media));
        operation.getResponses().addAPIResponse("default", response);
    }

    private static Schema schema() {
        return OASFactory.createSchema()
                .addType(Schema.SchemaType.OBJECT)
                .properties(Map.of(
                        "type", text(),
                        "title", text(),
                        "status", OASFactory.createSchema().addType(Schema.SchemaType.INTEGER),
                        "detail", text(),
                        "instance", text(),
                        "code", text(),
                        "trace_code", text()))
                .required(List.of("type", "title", "status", "code", "trace_code"));
    }

    private static Schema text() {
        return OASFactory.createSchema().addType(Schema.SchemaType.STRING);
    }
}
