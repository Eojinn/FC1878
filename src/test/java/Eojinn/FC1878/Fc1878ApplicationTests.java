package Eojinn.FC1878;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** 스프링 앱 전체가 문제없이 뜨는지 확인 (테스트용 MySQL 컨테이너 사용) */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class Fc1878ApplicationTests {

	@Test
	void contextLoads() {
	}

}
