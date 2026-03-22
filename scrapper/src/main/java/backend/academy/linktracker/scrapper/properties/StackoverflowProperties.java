package backend.academy.linktracker.scrapper.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Setter
@Getter
@ConfigurationProperties(prefix = "app.stackoverflow")
public class StackoverflowProperties {

    private String key;
    private String accessToken;

    public StackoverflowProperties() {
    }

}
