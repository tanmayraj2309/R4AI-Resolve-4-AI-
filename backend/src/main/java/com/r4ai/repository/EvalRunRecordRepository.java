package com.r4ai.repository;

import com.r4ai.model.EvalRunRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EvalRunRecordRepository extends JpaRepository<EvalRunRecord, Long> {
    List<EvalRunRecord> findTop10ByOrderByRunAtDesc();
}
