package backend.academy.linktracker.scrapper.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class TagRenameRequest {

    @NotBlank(message = "Новое название тега не должно быть пустым")
    private String newName;

    public TagRenameRequest() {
    }

    public TagRenameRequest(String newName) {
        this.newName = newName;
    }

}
