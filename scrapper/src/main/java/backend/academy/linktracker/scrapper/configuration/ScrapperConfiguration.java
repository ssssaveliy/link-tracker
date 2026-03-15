package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.properties.ScrapperProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class ScrapperConfiguration {

    private static final String GITHUB_BASE_URL = "https://api.github.com";
    private static final String STACKOVERFLOW_BASE_URL = "https://api.stackexchange.com/2.3";

    public ScrapperConfiguration() {
    }

    @Bean
    public RestClient githubRestClient() {
        return RestClient.builder()
            .baseUrl(GITHUB_BASE_URL)
            .build();
    }

    @Bean
    public RestClient stackoverflowRestClient() {
        return RestClient.builder()
            .baseUrl(STACKOVERFLOW_BASE_URL)
            .build();
    }

    @Bean
    public RestClient botRestClient(ScrapperProperties scrapperProperties) {
        return RestClient.builder()
            .baseUrl(scrapperProperties.getBotBaseUrl())
            .build();
    }
}
