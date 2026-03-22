package backend.academy.linktracker.scrapper.repository;

import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "scrapper.storage.access-type=SQL")
class SqlRepositoryContractTest extends AbstractRepositoryContractTest {

    @Override
    protected String expectedImplementationMarker() {
        return ".repository.sql.";
    }
}
