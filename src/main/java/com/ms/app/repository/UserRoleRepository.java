package com.ms.app.repository;

import com.ms.app.model.Role;
import com.ms.app.model.User;
import com.ms.app.model.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {
    boolean existsByUserAndRole(User user, Role role);

    @Query("select userRole.role.name from UserRole userRole where userRole.user.id = :userId")
    List<String> findRoleNamesByUserId(@Param("userId") Long userId);
}
