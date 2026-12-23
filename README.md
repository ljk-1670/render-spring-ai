# render-spring-ai

Spring Boot 4.2.1, Java 21, Gradle Groovy DSL, Spring MVC와 Thymeleaf로 만든 예제입니다. GET / 요청을 받으면 HomeController가 Model에 담은 점심 메뉴를 home.html에서 렌더링합니다.

## Render 배포

1. Render에서 Web Service를 만들고 이 저장소의 main 브랜치를 연결합니다.
2. Language에서 Docker를 선택합니다. Root Directory는 비워 두고 Dockerfile 경로는 ./Dockerfile로 둡니다.
3. Docker Command는 비워 두고 Health Check Path는 /로 지정합니다.

이미지 빌드 단계에서 Gradle로 실행 JAR을 만들고 실행 단계에서는 Java 21 JRE로 구동합니다. 서버는 Render가 전달하는 PORT를 사용하며 기본값은 8080입니다.

## 로컬 실행

```sh
docker build -t render-spring-ai .
docker run --rm -p 8080:8080 render-spring-ai
```

브라우저에서 http://localhost:8080/ 을 열면 점심 메뉴를 추천합니다. 음식 종류, 1인 예산, 매운맛 제외 여부를 고른 뒤 다시 뽑을 수 있습니다. 가격은 예시입니다.
