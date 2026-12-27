package br.com.recurring_Genx;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class RecurringGenxApplicationTests {

	@Test
	void contextLoads() {
	}

}
