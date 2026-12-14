package com.ms.app.service;

import com.ms.app.dto.FollowDTO;
import com.ms.app.model.Artist;
import com.ms.app.model.Follow;
import com.ms.app.model.User;
import com.ms.app.repository.ArtistRepository;
import com.ms.app.repository.FollowRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class FollowServiceImpl implements FollowService {
        private final FollowRepository followRepo;
        private final ArtistRepository artistRepo;
        public FollowServiceImpl(FollowRepository followRepo, ArtistRepository artistRepo) {
                this.followRepo = followRepo;
                this.artistRepo = artistRepo;
        }
        @Override
        public Follow create(FollowDTO follow, User requester) {
                requireAuthenticated(requester);
                Follow followEntity = new Follow();
                followEntity.setUser(requester);
                Artist artist = artistRepo.findById(follow.getArtistId())
                        .orElseThrow(() -> new IllegalArgumentException("Artist not found."));
                followEntity.setTargetType("ARTIST");
                followEntity.setTargetId(artist.getId());
                followEntity.setArtist(artist);
                return followRepo.save(followEntity);
        }
        @Override
        public void delete(Long id, User requester) {
                Follow follow = followRepo.findById(id)
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Follow not found"));
                requireOwnerOrAdmin(follow, requester);
                followRepo.delete(follow);
        }
        @Override
        public Page<Follow> findByArtistId(Long artistId, Pageable pageable) {
                Page<Follow> follows = followRepo.findByTargetTypeAndTargetId("ARTIST", artistId, pageable);
                Artist artist = artistRepo.findById(artistId).orElse(null);
                return follows.map(follow -> {
                        follow.setArtist(artist);
                        return follow;
                });
        }
        @Override
        public Page<Follow> findByUserId(Long userId, User requester, Pageable pageable) {
                requireOwnerOrAdmin(userId, requester);
                Page<Follow> follows = followRepo.findByUserId(userId, pageable);
                var artistsById = artistRepo.findByIdIn(follows.getContent().stream()
                                .filter(follow -> "ARTIST".equals(follow.getTargetType()))
                                .map(Follow::getTargetId)
                                .toList())
                        .stream()
                        .collect(Collectors.toMap(Artist::getId, Function.identity(), (first, ignored) -> first));
                follows.forEach(follow -> follow.setArtist(artistsById.get(follow.getTargetId())));
                return follows;
        }

        @Override
        public boolean isFollowing(Long artistId, User requester) {
                requireAuthenticated(requester);
                return followRepo.existsByUserIdAndTargetTypeAndTargetId(
                        requester.getId(), "ARTIST", artistId);
        }

        @Override
        public void unfollowArtist(Long artistId, User requester) {
                requireAuthenticated(requester);
                followRepo.deleteByUserIdAndTargetTypeAndTargetId(
                        requester.getId(), "ARTIST", artistId);
        }

        private void requireOwnerOrAdmin(Follow follow, User requester) {
                requireAuthenticated(requester);
                if ((follow.getUser() == null || !requester.getId().equals(follow.getUser().getId())) && !isAdmin()) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot modify this follow");
                }
        }

        private void requireOwnerOrAdmin(Long userId, User requester) {
                requireAuthenticated(requester);
                if (!requester.getId().equals(userId) && !isAdmin()) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot view these follows");
                }
        }

        private void requireAuthenticated(User requester) {
                if (requester == null || requester.getId() == null) {
                        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to access follows");
                }
        }

        private boolean isAdmin() {
                Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
                return authentication != null && authentication.getAuthorities().contains(
                        new SimpleGrantedAuthority("ROLE_ADMIN"));
        }
}
