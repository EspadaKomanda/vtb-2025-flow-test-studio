package ru.vtb.apitest.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectCreateDto {

    @NotBlank(message = "Название проекта обязательно")
    @Size(max = 255, message = "Название не должно превышать 255 символов")
    private String name;

    private String description;

    private Object openapiSpec;
}
