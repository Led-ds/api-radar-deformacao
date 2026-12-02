package com.ass.br.apiradar.domain.services;

import com.ass.br.apiradar.domain.model.Deformacao;
import com.ass.br.apiradar.presentation.dto.DeformacaoRequestDto;
import com.ass.br.apiradar.presentation.dto.DeformacaoResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

@Deprecated(forRemoval = true)
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "radar.legacy", name = "enabled", havingValue = "true")
public class DeformacaoService {

    private final AnaliseService analiseService;

    public DeformacaoResponseDto registrarDeformacao(DeformacaoRequestDto request) throws IOException {
        Deformacao deformacao = Deformacao.builder()
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .deslocamento(request.getDeslocamento())
                .risco(request.getRisco())
                .build();

        Deformacao deformacaoSalva = analiseService.salvarDeformacao(deformacao);
        return new DeformacaoResponseDto(deformacaoSalva);
    }

    public List<DeformacaoResponseDto> listarDeformacoes() {
        return analiseService.buscarDeformacoes().stream()
                .map(DeformacaoResponseDto::new)
                .toList();
    }
}



