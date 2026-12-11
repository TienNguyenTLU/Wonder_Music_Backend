package com.ms.app.controller;

import com.ms.app.dto.GenreDTO;
import com.ms.app.model.Genre;
import com.ms.app.service.GenreService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/genres")
public class GenreController {
    private final GenreService service;

    public GenreController(GenreService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public Genre create(@ModelAttribute GenreDTO genre, @RequestParam("image") MultipartFile image) {
        try {
            return service.create(genre, image);
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Genre cover upload failed", exception);
        }
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Genre update(@PathVariable Long id, @RequestBody GenreDTO genre) {
        return service.update(id, genre);
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Genre updateWithImage(
            @PathVariable Long id,
            @ModelAttribute GenreDTO genre,
            @RequestParam(value = "image", required = false) MultipartFile image) {
        try {
            return service.update(id, genre, image);
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Genre cover upload failed", exception);
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @GetMapping
    public List<Genre> all() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Genre get(@PathVariable Long id) {
        return service.findById(id);
    }
}
