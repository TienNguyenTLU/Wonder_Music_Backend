package com.ms.app.controller;

import com.ms.app.model.History;
import com.ms.app.model.User;
import com.ms.app.service.HistoryService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/history")
public class HistoryController {

    private final HistoryService service;

    public HistoryController(HistoryService service) {
        this.service = service;
    }

    @PostMapping
    public History create(@RequestBody History history, @AuthenticationPrincipal User requester) {
        return service.create(history, requester);
    }

    @GetMapping("/user/{id}")
    public Page<History> getByUser(
            @PathVariable Long id,
            @AuthenticationPrincipal User requester,
            @PageableDefault(sort = "listenedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.findByUser(id, requester, pageable);
    }
}
