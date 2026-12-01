package com.ass.br.apiradar.application.usecases;

import com.ass.br.apiradar.domain.services.AnaliseService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Deprecated(forRemoval = true)
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "radar.legacy", name = "enabled", havingValue = "true")
public class ProcessarImagemSAR {

    private final AnaliseService analiseService;

    public void executar(String imagemRadarId) {
        //analiseService.processarEAnalisarImagem(imagemRadarId, null);
    }
}
