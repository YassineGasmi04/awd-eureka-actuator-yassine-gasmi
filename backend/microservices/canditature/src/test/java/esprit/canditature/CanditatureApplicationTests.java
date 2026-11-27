package esprit.canditature;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "eureka.client.enabled=false") // pas d'enregistrement Eureka pendant les tests
class CanditatureApplicationTests {

	@Test
	void contextLoads() {
	}

}
