package backend.academy.linktracker.scrapper.properties;

import backend.academy.linktracker.scrapper.configuration.StorageAccessType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Setter
@Getter
@ConfigurationProperties(prefix = "scrapper.storage")
@Validated
public class StorageProperties {

    @NotNull
    private StorageAccessType accessType = StorageAccessType.SQL;

    @Min(50)
    @Max(500)
    private int pageSize = 100;

    public StorageProperties() {}
}
