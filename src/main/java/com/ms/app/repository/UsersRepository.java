package com.ms.app.repository;

import com.ms.app.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface UsersRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    Optional<User> findByEmail(String email);

    @Query("""
            select distinct u from User u
            where (:role = '' or exists (
                select 1 from UserRole ur where ur.user = u and ur.role.name = :role
            ))
              and (:query = '' or lower(coalesce(u.displayname, '')) like lower(concat('%', :query, '%'))
                   or lower(coalesce(u.username, '')) like lower(concat('%', :query, '%'))
                   or lower(coalesce(u.email, '')) like lower(concat('%', :query, '%')))
            """)
    Page<User> findAdminUsers(@Param("query") String query,
                              @Param("role") String role,
                              Pageable pageable);
}
