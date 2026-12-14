package com.ms.app.controller;

import com.ms.app.dto.GenreDTO;
import com.ms.app.model.Genre;
import com.ms.app.service.GenreService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/genres")
public class GenreController {
    private final GenreService service;

    public GenreController(GenreService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Genre create(@RequestBody GenreDTO genre) {
        return service.create(genre);
    }

    @PutMapping("/{id}")
    public Genre update(@PathVariable Long id, @RequestBody GenreDTO genre) {
        return service.update(id, genre);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @GetMapping
    public Page<Genre> all(@PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.findAll(pageable);
    }

    @GetMapping("/{id}")
    public Genre get(@PathVariable Long id) {
        return service.findById(id);
    }
}
