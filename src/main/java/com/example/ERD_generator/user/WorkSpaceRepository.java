package com.example.ERD_generator.user;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WorkSpaceRepository extends JpaRepository<WorkSpace, Long> {
    @EntityGraph(attributePaths = {
            "lines",
            "erdDiagram",
            "erdDiagram.nodes",
            "erdDiagram.nodes.attributes",
            "erdDiagram.edges",
            "relationalDiagram",
            "relationalDiagram.nodes",
            "relationalDiagram.nodes.attributes",
            "relationalDiagram.edges"
    })
    List<WorkSpace> findAllByOwnerIdOrderByUpdatedAtDesc(Long ownerId);

    @EntityGraph(attributePaths = {
            "lines",
            "erdDiagram",
            "erdDiagram.nodes",
            "erdDiagram.nodes.attributes",
            "erdDiagram.edges",
            "relationalDiagram",
            "relationalDiagram.nodes",
            "relationalDiagram.nodes.attributes",
            "relationalDiagram.edges"
    })
    Optional<WorkSpace> findByIdAndOwnerId(Long id, Long ownerId);

    @EntityGraph(attributePaths = {
            "lines",
            "erdDiagram",
            "erdDiagram.nodes",
            "erdDiagram.nodes.attributes",
            "erdDiagram.edges",
            "relationalDiagram",
            "relationalDiagram.nodes",
            "relationalDiagram.nodes.attributes",
            "relationalDiagram.edges"
    })
    Optional<WorkSpace> findByOwnerIdAndSelectedTrue(Long ownerId);
}
