package qartest.study.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Запрос на создание пользователя")
public class UserRequest {
    @NotBlank
    @Email
    @Size(max = 255)
    private String email;

    @Size(max = 255)
    @NotBlank
    private String firstName;

    @Size(max = 255)
    private String lastName;
}
