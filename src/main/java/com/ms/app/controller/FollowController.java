package com.ms.app.controller;

import com.ms.app.dto.FollowDTO;
import com.ms.app.model.Follow;
import com.ms.app.model.User;
import com.ms.app.service.FollowService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/follows")
public class FollowController {
        private final FollowService service;
        public FollowController(FollowService service) {
                this.service = service;
        }
        @PostMapping
        public Follow create(@RequestBody FollowDTO follow, @AuthenticationPrincipal User requester) {
                return service.create(follow, requester);
        }
        @DeleteMapping("/{id}")
        public void delete(@PathVariable Long id, @AuthenticationPrincipal User requester) {
                service.delete(id, requester);
        }
        @GetMapping("/artist/{artistId}")
        public Page<Follow> findByArtistId(
                @PathVariable Long artistId,
                @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
                return service.findByArtistId(artistId, pageable);
        }
        @GetMapping("/user/{userId}")
        public Page<Follow> findByUserId(
                @PathVariable Long userId,
                @AuthenticationPrincipal User requester,
                @PageableDefault(sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
                return service.findByUserId(userId, requester, pageable);
        }
        @GetMapping("/artist/{artistId}/me")
        public boolean isFollowing(@PathVariable Long artistId, @AuthenticationPrincipal User requester) {
                return service.isFollowing(artistId, requester);
        }
        @DeleteMapping("/artist/{artistId}/me")
        public void unfollowArtist(@PathVariable Long artistId, @AuthenticationPrincipal User requester) {
                service.unfollowArtist(artistId, requester);
        }
}
