package com.ms.app.repository;

import com.ms.app.model.Follow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
public interface FollowRepository extends JpaRepository<Follow, Long> {
        Page<Follow> findByTargetTypeAndTargetId(String targetType, Long targetId, Pageable pageable);
        Page<Follow> findByUserId(Long userId, Pageable pageable);
        boolean existsByUserIdAndTargetTypeAndTargetId(Long userId, String targetType, Long targetId);
        void deleteByUserIdAndTargetTypeAndTargetId(Long userId, String targetType, Long targetId);
}
