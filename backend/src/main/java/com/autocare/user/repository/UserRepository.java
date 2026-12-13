package com.autocare.user.repository;

import com.autocare.user.model.Role;
import com.autocare.user.model.User;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findAllByRoleOrderByCreatedAtDesc(Role role);

    long countByRole(Role role);

    long countByRoleAndActiveTrue(Role role);
}
