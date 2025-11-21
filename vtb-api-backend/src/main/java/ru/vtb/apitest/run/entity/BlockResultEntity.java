package ru.vtb.apitest.run.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Map;
import java.util.UUID;

/**
 * Результат выполнения блока в сценарии
 */
@Entity
@Table(name = "block_results")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BlockResultEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "run_id", nullable = false)
    private UUID runId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "run_id", insertable = false, updatable = false)
    private RunEntity run;

    @Column(name = "block_id", nullable = false)
    private String blockId;

    @Column(name = "block_name")
    private String blockName;

    @Column(name = "block_type")
    private String blockType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BlockStatus status;

    @Column(name = "status_code")
    private Integer statusCode;

    @Column(name = "method")
    private String method;

    @Column(name = "url", columnDefinition = "TEXT")
    private String url;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "headers", columnDefinition = "jsonb")
    private Map<String, String> headers;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", columnDefinition = "jsonb")
    private Map<String, Object> payload;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> response;

    @Column(columnDefinition = "TEXT")
    private String error;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "validation_result", columnDefinition = "jsonb")
    private Map<String, Object> validationResult;

    @Column(name = "execution_time_ms")
    private Long executionTimeMs;

    public enum BlockStatus {
        SUCCESS,
        FAILED,
        SKIPPED
    }
}
