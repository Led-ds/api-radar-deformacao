package com.ass.br.apiradar.evidence.domain.ports.output;

import com.ass.br.apiradar.evidence.domain.model.PublishedEvidence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Porta de persistência para evidências publicadas externas (Grupo A),
 * independente da cadeia interna de processamento Radar++.
 */
public interface PublishedEvidenceRepositoryPort {

    PublishedEvidence save(PublishedEvidence evidence);

    List<PublishedEvidence> findAllOrderedByRegistration();

    Optional<PublishedEvidence> findById(UUID id);

    List<PublishedEvidence> findAllByIdsInOrder(List<UUID> ids);
}
