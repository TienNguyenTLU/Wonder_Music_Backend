package com.ms.app.service;

import com.ms.app.dto.FollowDTO;
import com.ms.app.model.Follow;
import com.ms.app.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface FollowService {
        Follow create(FollowDTO follow, User requester);
        void delete(Long id, User requester);
        Page<Follow> findByArtistId(Long artistId, Pageable pageable);
        Page<Follow> findByUserId(Long userId, User requester, Pageable pageable);
        boolean isFollowing(Long artistId, User requester);
        void unfollowArtist(Long artistId, User requester);
}
