package ru.vtb.apitest.ai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

/**
 * DTO для запроса регенерации блока с комментарием
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegenerateBlockRequestDto {

    /**
     * Комментарий пользователя о том, что нужно изменить
     */
    @NotBlank(message = "Комментарий не может быть пустым")
    private String comment;
}
