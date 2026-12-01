package com.ass.br.apiradar.architecture;

import com.ass.br.apiradar.application.usecases.ProcessarImagemSAR;
import com.ass.br.apiradar.domain.services.AnaliseService;
import com.ass.br.apiradar.domain.services.DeformacaoService;
import com.ass.br.apiradar.domain.services.ProcessamentoService;
import com.ass.br.apiradar.infrastructure.apis.FastAPIClientPy;
import com.ass.br.apiradar.infrastructure.apis.NasaOpenDataClient;
import com.ass.br.apiradar.infrastructure.component.GeoToolsProcessor;
import com.ass.br.apiradar.infrastructure.config.CorsConfig;
import com.ass.br.apiradar.infrastructure.config.FeignConfig;
import com.ass.br.apiradar.infrastructure.config.S3Config;
import com.ass.br.apiradar.presentation.controllers.DeformacaoController;
import com.ass.br.apiradar.presentation.controllers.ImagemRadarController;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Garante que o fluxo legado (risco automático, CNN FastAPI, imagem óptica NASA e endpoints /api/analise e /api/imagens)
 * permanece desativado e isolado no contexto padrão da aplicação.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Isolamento do Legado Semântico (Haversine, Risco Automático e CNN)")
class LegacySemanticIsolationTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Nenhum bean legado de risco automático, CNN ou S3/Feign legado deve estar ativo por padrão")
    void legacyBeansShouldNotBeLoadedByDefault() {
        assertThat(applicationContext.getBeansOfType(DeformacaoController.class)).isEmpty();
        assertThat(applicationContext.getBeansOfType(ImagemRadarController.class)).isEmpty();
        assertThat(applicationContext.getBeansOfType(AnaliseService.class)).isEmpty();
        assertThat(applicationContext.getBeansOfType(DeformacaoService.class)).isEmpty();
        assertThat(applicationContext.getBeansOfType(ProcessamentoService.class)).isEmpty();
        assertThat(applicationContext.getBeansOfType(ProcessarImagemSAR.class)).isEmpty();
        assertThat(applicationContext.getBeansOfType(GeoToolsProcessor.class)).isEmpty();
        assertThat(applicationContext.getBeansOfType(FastAPIClientPy.class)).isEmpty();
        assertThat(applicationContext.getBeansOfType(NasaOpenDataClient.class)).isEmpty();
        assertThat(applicationContext.getBeansOfType(FeignConfig.class)).isEmpty();
        assertThat(applicationContext.getBeansOfType(S3Config.class)).isEmpty();
        assertThat(applicationContext.getBeansOfType(CorsConfig.class)).isEmpty();
    }

    @Test
    @DisplayName("Endpoints legados /api/analise/* e /api/imagens/* não devem estar expostos")
    void legacyEndpointsShouldNotBeExposed() throws Exception {
        mockMvc.perform(get("/api/analise/deformacoes"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/imagens/download/nome/test.png"))
                .andExpect(status().isNotFound());
    }
}
