package com.ms.app.service;

import com.ms.app.model.History;
import com.ms.app.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface HistoryService {
    History create(History history, User requester);
    Page<History> findByUser(Long id, User requester, Pageable pageable);
}
