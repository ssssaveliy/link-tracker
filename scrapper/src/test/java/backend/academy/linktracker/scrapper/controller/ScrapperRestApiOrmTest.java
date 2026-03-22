package backend.academy.linktracker.scrapper.controller;

import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "scrapper.storage.access-type=ORM")
class ScrapperRestApiOrmTest extends AbstractScrapperRestApiTest {
}
