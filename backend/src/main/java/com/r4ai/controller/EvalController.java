package com.r4ai.controller;

import com.r4ai.dto.EvalRunSummary;
import com.r4ai.dto.GoldenCase;
import com.r4ai.service.EvalService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/evals")
public class EvalController {

    private final EvalService evalService;

    public EvalController(EvalService evalService) {
        this.evalService = evalService;
    }

    @GetMapping("/dataset")
    public List<GoldenCase> getGoldenDataset() {
        return evalService.loadGoldenDataset();
    }

    @PostMapping("/run")
    public EvalRunSummary runEvalSuite() {
        return evalService.runFullSuite();
    }

    @GetMapping("/runs")
    public List<EvalRunSummary> getRecentRuns() {
        return evalService.getRecentRuns();
    }
}
