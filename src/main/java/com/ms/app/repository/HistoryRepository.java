package com.ms.app.repository;
import com.ms.app.model.History;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface HistoryRepository extends JpaRepository<History, Long> {
    Page<History> findByUserIdOrderByListenedAtDesc(Long userId, Pageable pageable);

    List<History> findBySongId(Long songId);
}
