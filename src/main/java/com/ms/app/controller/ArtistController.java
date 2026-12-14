package com.ms.app.controller;

import com.ms.app.dto.ArtistDTO;
import com.ms.app.model.Artist;
import com.ms.app.service.ArtistService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/artists")
public class ArtistController {
    private final ArtistService service;
    public ArtistController(ArtistService service) {
        this.service = service;
    }

    @PostMapping
    public Artist create(@RequestBody ArtistDTO artist) {
        return service.create(artist);
    }

    @PutMapping("/{id}")
    public Artist update(@PathVariable Long id, @RequestBody ArtistDTO artist) {
        return service.update(id, artist);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @GetMapping
    public Page<Artist> all(@PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return service.findAll(pageable);
    }

    @GetMapping("/{id}")
    public Artist get(@PathVariable Long id) {
        return service.findById(id);
    }
}
