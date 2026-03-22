package backend.academy.linktracker.scrapper.properties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.URL;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Setter
@Getter
@ConfigurationProperties(prefix = "scrapper")
@Validated
public class ScrapperProperties {

    @NotBlank
    @URL
    private String botBaseUrl;

    @Positive
    private long intervalMs;

    public ScrapperProperties() {
    }

}
