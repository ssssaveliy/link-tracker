package backend.academy.linktracker.scrapper.properties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.hibernate.validator.constraints.URL;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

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

    public String getBotBaseUrl() {
        return botBaseUrl;
    }

    public void setBotBaseUrl(String botBaseUrl) {
        this.botBaseUrl = botBaseUrl;
    }

    public long getIntervalMs() {
        return intervalMs;
    }

    public void setIntervalMs(long intervalMs) {
        this.intervalMs = intervalMs;
    }
}
