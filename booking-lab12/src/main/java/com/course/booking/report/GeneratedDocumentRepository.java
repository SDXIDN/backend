package com.course.booking.report;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface GeneratedDocumentRepository extends JpaRepository<GeneratedDocumentEntity, Long> {

    Optional<GeneratedDocumentEntity> findByDocTypeAndDocKey(String docType, String docKey);
}
