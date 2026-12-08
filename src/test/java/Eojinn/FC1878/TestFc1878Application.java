package Eojinn.FC1878;

import org.springframework.boot.SpringApplication;

/** 개발할 때 Docker 로 테스트용 MySQL 을 자동으로 띄워서 서버를 실행하는 시작점 */
public class TestFc1878Application {

	/** 원래 앱 시작점에 테스트용 컨테이너 설정을 붙여 실행 */
	public static void main(String[] args) {
		SpringApplication.from(Fc1878Application::main).with(TestcontainersConfiguration.class).run(args);
	}

}
