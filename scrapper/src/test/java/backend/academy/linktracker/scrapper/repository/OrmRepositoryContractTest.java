package backend.academy.linktracker.scrapper.repository;

import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "scrapper.storage.access-type=ORM")
class OrmRepositoryContractTest extends AbstractRepositoryContractTest {

    @Override
    protected String expectedImplementationMarker() {
        return ".repository.orm.";
    }
}
