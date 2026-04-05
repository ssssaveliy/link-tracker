package backend.academy.linktracker.scrapper.configuration;

import backend.academy.linktracker.scrapper.properties.GithubProperties;
import backend.academy.linktracker.scrapper.properties.ScrapperProperties;
import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties({ScrapperProperties.class, GithubProperties.class, StackoverflowProperties.class})
public class ScrapperConfiguration {

    @Bean
    public RestClient gitHubRestClient() {
        return RestClient.builder().baseUrl("https://api.github.com").build();
    }

    @Bean
    public RestClient stackOverflowRestClient() {
        return RestClient.builder().baseUrl("https://api.stackexchange.com/2.3").build();
    }

    @Bean
    @Qualifier("botRestClient")
    public RestClient botRestClient(ScrapperProperties scrapperProperties) {
        return RestClient.builder().baseUrl(scrapperProperties.getBotBaseUrl()).build();
    }

    @Bean
    public ExecutorService scrapperTaskExecutor(ScrapperProperties scrapperProperties) {
        return Executors.newFixedThreadPool(scrapperProperties.getConcurrentThreads());
    }
}
