package qartest.study.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserPatchRequest {
    @Size(max = 255)
    @NotBlank
    private String firstName;

    @Size(max = 255)
    private String lastName;
}
