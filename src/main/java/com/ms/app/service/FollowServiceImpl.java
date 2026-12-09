package com.ms.app.service;

import com.ms.app.dto.FollowDTO;
import com.ms.app.model.Artist;
import com.ms.app.model.Follow;
import com.ms.app.repository.ArtistRepository;
import com.ms.app.repository.FollowRepository;
import com.ms.app.repository.UsersRepository;
import org.springframework.stereotype.Service;

import java.util.List;
@Service
public class FollowServiceImpl implements FollowService {
        private final FollowRepository followRepo;
        private final UsersRepository userRepo;
        private final ArtistRepository artistRepo;
        public FollowServiceImpl(FollowRepository followRepo, UsersRepository userRepo, ArtistRepository artistRepo) {
                this.followRepo = followRepo;
                this.userRepo = userRepo;
                this.artistRepo = artistRepo;
        }
        @Override
        public Follow create(FollowDTO follow) {
                Follow followEntity = new Follow();
                followEntity.setUser(userRepo.findById(follow.getUserId())
                        .orElseThrow(() -> new IllegalArgumentException("User not found.")));
                Artist artist = artistRepo.findById(follow.getArtistId())
                        .orElseThrow(() -> new IllegalArgumentException("Artist not found."));
                followEntity.setTargetType("ARTIST");
                followEntity.setTargetId(artist.getId());
                followEntity.setArtist(artist);
                return followRepo.save(followEntity);
        }
        @Override
        public void delete(Long id) {
                followRepo.deleteById(id);
        }
        @Override
        public List<Follow> findByArtistId(Long artistId) {
                List<Follow> follows = followRepo.findByTargetTypeAndTargetId("ARTIST", artistId);
                Artist artist = artistRepo.findById(artistId).orElse(null);
                follows.forEach(follow -> follow.setArtist(artist));
                return follows;
        }
        @Override
        public List<Follow> findByUserId(Long userId) {
                List<Follow> follows = followRepo.findByUserId(userId);
                follows.stream()
                        .filter(follow -> "ARTIST".equals(follow.getTargetType()))
                        .forEach(follow -> follow.setArtist(
                                artistRepo.findById(follow.getTargetId()).orElse(null)));
                return follows;
        }
}
