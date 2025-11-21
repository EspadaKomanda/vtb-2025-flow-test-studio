package ru.vtb.apitest.run.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.vtb.apitest.run.entity.RunEntity;

import java.util.List;
import java.util.UUID;

public interface RunRepository extends JpaRepository<RunEntity, UUID> {

    List<RunEntity> findAllByOrderByStartedAtDesc();

    List<RunEntity> findByScenarioIdOrderByStartedAtDesc(UUID scenarioId);

    List<RunEntity> findByStatusOrderByStartedAtDesc(RunEntity.RunStatus status);
}
