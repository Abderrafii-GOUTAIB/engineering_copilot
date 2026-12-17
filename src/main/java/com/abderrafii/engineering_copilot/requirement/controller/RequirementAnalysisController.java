package com.abderrafii.engineering_copilot.requirement.controller;

import com.abderrafii.engineering_copilot.requirement.model.RequirementAnalysisResponse;
import com.abderrafii.engineering_copilot.requirement.model.RequirementRequest;
import com.abderrafii.engineering_copilot.requirement.service.RequirementAnalysisService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import org.springframework.http.MediaType;

@RestController
@RequestMapping("/api/requirements")
public class RequirementAnalysisController {

    private final RequirementAnalysisService service;

    public RequirementAnalysisController(
            RequirementAnalysisService service) {
        this.service = service;
    }

    @PostMapping("/analyze")
    public RequirementAnalysisResponse analyze(
            @Valid @RequestBody RequirementRequest request) {

        return service.analyze(request.requirement());
    }

    @PostMapping(
            value = "/analyze/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE
    )
    public Flux<String> analyzeStream(
            @Valid @RequestBody RequirementRequest request) {

        return service.analyzeStream(request.requirement());
    }
}