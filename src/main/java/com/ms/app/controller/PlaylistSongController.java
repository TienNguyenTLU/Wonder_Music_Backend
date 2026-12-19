package com.ms.app.controller;

import com.ms.app.dto.PlaylistSongDTO;
import com.ms.app.dto.PlayListSongResponse;
import com.ms.app.model.User;
import com.ms.app.service.PlaylistSongService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/playlist-songs")
public class PlaylistSongController {

    private final PlaylistSongService service;

    public PlaylistSongController(PlaylistSongService service) {
        this.service = service;
    }

    @PostMapping
    public PlayListSongResponse add(@RequestBody PlaylistSongDTO ps, @AuthenticationPrincipal User requester) {
        return service.addSong(ps, requester);
    }

    @DeleteMapping("/{playlistId}/{songId}")
    public void remove(@PathVariable Long playlistId, @PathVariable Long songId,
                       @AuthenticationPrincipal User requester) {
        service.removeSong(playlistId, songId, requester);
    }
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id, @AuthenticationPrincipal User requester) {
        service.deleteById(id, requester);
    }

    @GetMapping("/playlist/{id}")
    public Page<PlayListSongResponse> getByPlaylist(
            @PathVariable Long id,
            @AuthenticationPrincipal User requester,
            @PageableDefault(sort = "position", direction = Sort.Direction.ASC) Pageable pageable) {
        return service.findByPlaylist(id, requester, pageable);
    }
}
