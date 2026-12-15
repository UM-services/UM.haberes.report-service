package um.haberes.report.reports.detallecodigo;

import tools.jackson.databind.DeserializationFeature;

import tools.jackson.databind.json.JsonMapper;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import um.haberes.report.shared.infrastructure.client.haberes.core.dto.CodigoDto;
import um.haberes.report.shared.infrastructure.client.haberes.core.dto.ItemDto;
import um.haberes.report.shared.infrastructure.client.haberes.core.dto.NovedadAcumuladoDto;
import um.haberes.report.shared.infrastructure.client.haberes.core.dto.PersonaDto;
import um.haberes.report.support.AbstractReportIntegrationTest;
import um.haberes.report.support.Fixtures;
import um.haberes.report.support.GoldenFiles;
import um.haberes.report.support.ReportHttp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** Namespace del frontend para el "Detalle por Código". */
class DetalleCodigoUiTest extends AbstractReportIntegrationTest {

    private static final String BASE = "/api/haberes/report/ui/detalleCodigo";
    private static final String API_KEY = "test-api-key";
    private static final String HEADER = "X-API-Key";

    @Test
    void devuelveElDetalleDelCodigo() throws Exception {
        stubNormal();

        MvcResult result = mockMvc.perform(get(BASE + "/data/31/2026/9").header(HEADER, API_KEY))
                .andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        var json = JsonMapper.builder().disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES).build().readTree(result.getResponse().getContentAsString());
        assertThat(json.get("codigoId").asString()).isEqualTo("31");
        assertThat(json.get("codigoNombre").asString()).isEqualTo("Antigüedad");
        assertThat(json.get("filas")).hasSize(3);
        var gomez = json.get("filas").get(0);
        assertThat(gomez.get("legajoId").asString()).isEqualTo("1001");
        assertThat(gomez.get("liquidado").asString()).isEqualTo("123.456,78");
        assertThat(gomez.get("novedad").asString()).isEqualTo("1.000,50");
        assertThat(gomez.get("cantidad").asString()).isEqualTo("2");
        var perez = json.get("filas").get(1);
        assertThat(perez.get("novedad").asString()).isEmpty();
        assertThat(perez.get("cantidad").asString()).isEmpty();
        var lopez = json.get("filas").get(2);
        assertThat(lopez.get("liquidado").asString()).isEmpty();
        assertThat(lopez.get("novedad").asString()).isEqualTo("250,00");
    }

    @Test
    void descargaElPdfDelPeriodo() throws Exception {
        stubNormal();

        MvcResult result = mockMvc.perform(get(BASE + "/pdf/31/2026/9").header(HEADER, API_KEY))
                .andReturn();

        byte[] pdf = ReportHttp.assertAttachment(result, "detallecodigo.pdf");
        GoldenFiles.assertPdf("detallecodigo", "normal", pdf);
    }

    @Test
    void descargaElXlsxDelPeriodo() throws Exception {
        stubNormal();

        MvcResult result = mockMvc.perform(get(BASE + "/xlsx/31/2026/9").header(HEADER, API_KEY))
                .andReturn();

        byte[] xlsx = ReportHttp.assertAttachment(result, "detallecodigo.xlsx");
        GoldenFiles.assertWorkbook("detallecodigo", "normal-xlsx", xlsx);
    }

    @Test
    void descargaElPdfSinDatos() throws Exception {
        stubVacio();

        MvcResult result = mockMvc.perform(get(BASE + "/pdf/31/2026/9").header(HEADER, API_KEY))
                .andReturn();

        byte[] pdf = ReportHttp.assertAttachment(result, "detallecodigo.pdf");
        GoldenFiles.assertPdf("detallecodigo", "vacio", pdf);
    }

    @Test
    void descargaElXlsxSinDatos() throws Exception {
        stubVacio();

        MvcResult result = mockMvc.perform(get(BASE + "/xlsx/31/2026/9").header(HEADER, API_KEY))
                .andReturn();

        byte[] xlsx = ReportHttp.assertAttachment(result, "detallecodigo.xlsx");
        GoldenFiles.assertWorkbook("detallecodigo", "vacio-xlsx", xlsx);
    }

    private void stubNormal() {
        JsonNode fixture = Fixtures.node("detallecodigo", "normal");
        when(codigoClient.findByCodigoId(31))
                .thenReturn(Fixtures.one(fixture, "codigo", CodigoDto.class));
        when(itemClient.findAllByCodigoId(31, 2026, 9))
                .thenReturn(Fixtures.list(fixture, "items", ItemDto.class));
        when(novedadAcumuladoClient.findAllByCodigo(31, 2026, 9))
                .thenReturn(Fixtures.list(fixture, "novedades", NovedadAcumuladoDto.class));
        when(personaClient.findAllByLiquidado(2026, 9))
                .thenReturn(Fixtures.list(fixture, "personas", PersonaDto.class));
    }

    private void stubVacio() {
        JsonNode fixture = Fixtures.node("detallecodigo", "vacio");
        when(codigoClient.findByCodigoId(31))
                .thenReturn(Fixtures.one(fixture, "codigo", CodigoDto.class));
        when(itemClient.findAllByCodigoId(31, 2026, 9))
                .thenReturn(Fixtures.list(fixture, "items", ItemDto.class));
        when(novedadAcumuladoClient.findAllByCodigo(31, 2026, 9))
                .thenReturn(Fixtures.list(fixture, "novedades", NovedadAcumuladoDto.class));
        when(personaClient.findAllByLiquidado(2026, 9))
                .thenReturn(Fixtures.list(fixture, "personas", PersonaDto.class));
    }
}
