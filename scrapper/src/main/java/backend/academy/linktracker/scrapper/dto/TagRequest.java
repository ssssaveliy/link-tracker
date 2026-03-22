package backend.academy.linktracker.scrapper.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class TagRequest {

    @NotBlank(message = "Название тега не должно быть пустым")
    private String name;

    public TagRequest() {
    }

    public TagRequest(String name) {
        this.name = name;
    }

}
