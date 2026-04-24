package com.example.ERD_generator.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    @EntityGraph(attributePaths = {"workSpaces", "selectedWorkSpace"})
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
