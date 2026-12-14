package com.ms.app.service;

import com.ms.app.model.History;
import com.ms.app.model.User;
import com.ms.app.repository.HistoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class HistoryServiceImpl implements HistoryService {

    private final HistoryRepository repo;

    public HistoryServiceImpl(HistoryRepository repo) {
        this.repo = repo;
    }

    @Override
    public History create(History history, User requester) {
        if (requester == null || requester.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to record listening history");
        }
        history.setUser(requester);
        return repo.save(history);
    }

    @Override
    public Page<History> findByUser(Long id, User requester, Pageable pageable) {
        if (requester == null || requester.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in to access listening history");
        }
        if (!requester.getId().equals(id) && !isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only view your own listening history");
        }
        return repo.findByUserIdOrderByListenedAtDesc(id, pageable);
    }

    private boolean isAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().contains(
                new SimpleGrantedAuthority("ROLE_ADMIN"));
    }
}
