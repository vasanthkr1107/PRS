package com.pugazhtex.repository;

import com.pugazhtex.model.Role;
import com.pugazhtex.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByPhone(String phone);
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);
    Optional<User> findByRole(Role role);
    long countByRole(Role role);
    List<User> findByRoleOrderByCreatedAtDesc(Role role);
    Page<User> findByRoleOrderByCreatedAtDesc(Role role, Pageable pageable);
    List<User> findTop5ByRoleOrderByCreatedAtDesc(Role role);
}
