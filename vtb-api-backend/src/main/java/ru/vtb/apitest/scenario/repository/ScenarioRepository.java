package ru.vtb.apitest.scenario.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.vtb.apitest.scenario.entity.ScenarioEntity;

import java.util.List;
import java.util.UUID;

public interface ScenarioRepository extends JpaRepository<ScenarioEntity, UUID> {

    List<ScenarioEntity> findAllByOrderByCreatedAtDesc();

    List<ScenarioEntity> findByProjectIdOrderByCreatedAtDesc(UUID projectId);

    @Query("SELECT s FROM ScenarioEntity s WHERE " +
            "LOWER(s.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(s.description) LIKE LOWER(CONCAT('%', :search, '%'))")
    List<ScenarioEntity> searchScenarios(@Param("search") String search);

    boolean existsByProjectIdAndName(UUID projectId, String name);

    long countByProjectId(UUID projectId);
}
