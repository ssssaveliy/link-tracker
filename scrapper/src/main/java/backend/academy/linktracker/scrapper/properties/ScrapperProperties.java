package backend.academy.linktracker.scrapper.properties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Setter
@Getter
@ConfigurationProperties(prefix = "scrapper")
@Validated
public class ScrapperProperties {

    @NotBlank
    private String botBaseUrl = "http://localhost:8080";

    @Positive
    private long intervalMs = 10_000L;

    @Positive
    private int concurrentThreads = 1;

    public ScrapperProperties() {}
}
