package com.example.ERD_generator.user;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkSpaceRepository extends JpaRepository<WorkSpace, Long> {
    List<WorkSpace> findAllByOwnerIdOrderByUpdatedAtDesc(Long ownerId);
    Optional<WorkSpace> findByIdAndOwnerId(Long id, Long ownerId);
    Optional<WorkSpace> findByOwnerIdAndSelectedTrue(Long ownerId);
}
