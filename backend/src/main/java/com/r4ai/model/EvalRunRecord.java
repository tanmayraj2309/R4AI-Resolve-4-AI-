package com.r4ai.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "eval_runs")
public class EvalRunRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Instant runAt;

    private int totalCases;

    private int passedCases;

    private double averageJudgeScore;

    @Column(nullable = false, length = 32000)
    private String resultsJson;

    public EvalRunRecord() {
    }

    public EvalRunRecord(int totalCases, int passedCases, double averageJudgeScore, String resultsJson) {
        this.runAt = Instant.now();
        this.totalCases = totalCases;
        this.passedCases = passedCases;
        this.averageJudgeScore = averageJudgeScore;
        this.resultsJson = resultsJson;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Instant getRunAt() {
        return runAt;
    }

    public void setRunAt(Instant runAt) {
        this.runAt = runAt;
    }

    public int getTotalCases() {
        return totalCases;
    }

    public void setTotalCases(int totalCases) {
        this.totalCases = totalCases;
    }

    public int getPassedCases() {
        return passedCases;
    }

    public void setPassedCases(int passedCases) {
        this.passedCases = passedCases;
    }

    public double getAverageJudgeScore() {
        return averageJudgeScore;
    }

    public void setAverageJudgeScore(double averageJudgeScore) {
        this.averageJudgeScore = averageJudgeScore;
    }

    public String getResultsJson() {
        return resultsJson;
    }

    public void setResultsJson(String resultsJson) {
        this.resultsJson = resultsJson;
    }
}
