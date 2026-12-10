package com.ass.br.apiradar.shared.domain.exceptions;

/**
 * Exceção lançada quando os registros persistidos do par comparativo mudaram após
 * a visualização na tela, exigindo reavaliação antes de exportar o novo PDF.
 */
public class StaleComparisonAssessmentException extends DomainException {

    public StaleComparisonAssessmentException(String message) {
        super("ERR_STALE_COMPARISON_ASSESSMENT", message);
    }
}
