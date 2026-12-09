package com.ms.app.repository;

import com.ms.app.model.Role;
import com.ms.app.model.User;
import com.ms.app.model.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {
    boolean existsByUserAndRole(User user, Role role);
}
