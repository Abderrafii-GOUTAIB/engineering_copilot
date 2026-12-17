package com.abderrafii.engineering_copilot.document.controller;

import com.abderrafii.engineering_copilot.document.model.DocumentSearchRequest;
import com.abderrafii.engineering_copilot.document.model.DocumentSearchResponse;
import com.abderrafii.engineering_copilot.document.service.DocumentSearchService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
public class DocumentSearchController {

    private final DocumentSearchService searchService;

    public DocumentSearchController(
            DocumentSearchService searchService) {
        this.searchService = searchService;
    }

    @PostMapping("/search")
    public List<DocumentSearchResponse> search(
            @Valid @RequestBody DocumentSearchRequest request) {

        return searchService.search(request);
    }
}