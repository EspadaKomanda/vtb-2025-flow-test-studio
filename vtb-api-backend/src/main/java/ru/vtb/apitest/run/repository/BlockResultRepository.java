package ru.vtb.apitest.run.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.vtb.apitest.run.entity.BlockResultEntity;

import java.util.List;
import java.util.UUID;

public interface BlockResultRepository extends JpaRepository<BlockResultEntity, UUID> {

    List<BlockResultEntity> findByRunIdOrderByBlockIdAsc(UUID runId);

    void deleteByRunId(UUID runId);
}
