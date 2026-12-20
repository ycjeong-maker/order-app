# 미니 주문 서비스 — 애플리케이션 설명서

DevOps 케이스 스터디용 애플리케이션입니다. 앱 코드는 완성된 상태이고,
**빌드 · 컨테이너화 · 배포 · 모니터링은 스터디에서 직접 진행**합니다.

## 구성

```
order-app/
├── compose.yaml          # (5편) mysql · redis · kafka · kafka-ui
├── db/01-init.sql        # (5편) users · products · orders 테이블
├── order-api/            # 주방: 로그인·메뉴·주문 API (Spring Boot, 8080)
├── order-consumer/       # 요리사: Kafka 주문 처리 (Spring Boot, 8081)
└── web/                  # 홀: 화면 + Nginx 리버스 프록시 (80)
    ├── html/             #   index.html · app.js · style.css
    └── templates/        #   default.conf.template (nginx 설정)
```

```
브라우저 ─▶ web(Nginx) ─/api─▶ order-api ─┬─▶ MySQL (users, products, orders)
                                          ├─▶ Redis (로그인 세션)
                                          └─▶ Kafka order-created ─▶ order-consumer ─▶ MySQL (status: DONE)
                                                                         └ 실패 3회 ─▶ order-created.DLT (status: FAILED)
```

- Spring Boot 3.5.6 · Java 21 · Gradle 8.14.3 (wrapper 포함)
- 모듈마다 Gradle 프로젝트가 따로 있어요 → Jenkins 파이프라인도 모듈별로 만들면 돼요

## order-api (8080)

| 메서드 | 경로 | 로그인 | 설명 |
|---|---|---|---|
| POST | `/api/auth/signup` | | 회원가입 `{username, password}` → 201 |
| POST | `/api/auth/login` | | 로그인 → Redis에 세션 생성, `SESSION` 쿠키 발급 |
| POST | `/api/auth/logout` | | 세션 삭제 → 204 |
| GET | `/api/auth/me` | ✅ | 내 정보 |
| GET | `/api/products` | | 메뉴 목록 |
| GET | `/api/products/{id}` | | 메뉴 1개 |
| POST | `/api/orders` | ✅ | 주문 `{productId, quantity}` → **202**, PENDING 저장 후 Kafka 발행 |
| GET | `/api/orders` | ✅ | 내 주문 최근 20개 |
| GET | `/api/orders/{id}` | ✅ | 주문 1개 (상태 폴링용) |
| GET | `/api/chaos/slow?ms=2000` | | 🧪 응답 지연 (최대 10초) |
| GET | `/api/chaos/error?rate=0.5` | | 🧪 확률적 500 에러 |
| GET | `/api/chaos/db-slow?seconds=2` | | 🧪 DB 슬로우 쿼리 (`SELECT SLEEP`) |
| GET | `/api/chaos/cpu?ms=3000` | | 🧪 CPU 부하 |
| GET | `/actuator/health` | | 전체 상태 (DB·Redis 포함) |
| GET | `/actuator/health/liveness` | | 쿠버네티스 livenessProbe용 |
| GET | `/actuator/health/readiness` | | 쿠버네티스 readinessProbe용 |

- 시연·부하테스트용 계정 `demo / demo1234`가 앱 시작 시 자동 생성돼요 (`DEMO_USER_ENABLED=false`로 끔)
- 에러 응답 모양: `{"code": "LOGIN_REQUIRED", "message": "로그인이 필요합니다.", "timestamp": "..."}`
- DB·Redis 연결 장애는 **503 STORAGE_UNAVAILABLE**로 구분돼요 (모니터링에서 원인 파악용)
- Kafka가 죽어 있으면 주문 API가 최대 5초 지연된 뒤 응답해요 (주문은 PENDING으로 남음) → 장애 시나리오로 활용

## order-consumer (8081)

| 메서드 | 경로 | 설명 |
|---|---|---|
| GET | `/chaos` | 현재 장애 주입 설정 |
| POST | `/chaos?delayMs=3000&failRate=0` | 🧪 처리 지연 → **consumer lag 증가** |
| POST | `/chaos?delayMs=0&failRate=1` | 🧪 처리 실패 → 재시도 2회 → DLT 이동, 주문 FAILED |
| POST | `/chaos?delayMs=0&failRate=0` | 정상 복구 |
| GET | `/actuator/health` | 상태 |

- 같은 메시지가 두 번 와도 `WHERE status='PENDING'` 조건으로 한 번만 처리돼요 (멱등성)
- 동시 처리 수 `KAFKA_CONCURRENCY=3` (토픽 파티션 3개와 같게)

PowerShell에서 호출 예:
```powershell
Invoke-RestMethod -Method Post "http://localhost:8081/chaos?delayMs=3000&failRate=0"
```
Mac 터미널:
```bash
curl -X POST "http://localhost:8081/chaos?delayMs=3000&failRate=0"
```

## 환경변수 (12-Factor: 설정은 코드 밖에서 주입)

| 변수 | 기본값 | 사용 | 설명 |
|---|---|---|---|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | localhost / 3306 / orderdb | api, consumer | MySQL 위치 |
| `DB_USERNAME` / `DB_PASSWORD` | root / 1234 | api, consumer | **운영에서는 Secret으로 주입** |
| `DB_POOL_SIZE` | 10 / 5 | api / consumer | 커넥션 풀 크기 |
| `REDIS_HOST` / `REDIS_PORT` | localhost / 6379 | api | 세션 저장소 |
| `KAFKA_BOOTSTRAP_SERVERS` | localhost:9092 | api, consumer | compose 안에서는 `kafka:19092` |
| `KAFKA_TOPIC_REPLICAS` | 1 | api, consumer | MSK에서는 3 |
| `KAFKA_CONSUMER_GROUP` | order-consumer | consumer | |
| `KAFKA_CONCURRENCY` | 3 | consumer | |
| `CHAOS_ENABLED` | true | api | false면 `/api/chaos` 자체가 사라짐 |
| `CONSUMER_DELAY_MS` / `CONSUMER_FAIL_RATE` | 0 / 0 | consumer | 시작부터 장애 주입 |
| `DEMO_USER_ENABLED` | true | api | |
| `API_UPSTREAM` | (필수) | web | nginx가 /api를 보낼 곳 |

## 로컬에서 실행해 보기 (빌드·컨테이너화 전)

1. 인프라 켜기 (order-app 폴더): `docker compose up -d`
2. **order-api** 실행: IntelliJ에서 `order-api` 폴더 열기 → `OrderApiApplication` ▶
   (또는 터미널 `cd order-api` → Windows `.\gradlew.bat bootRun` / Mac `./gradlew bootRun`)
3. **order-consumer** 실행: IntelliJ 새 창으로 `order-consumer` 열기 → `OrderConsumerApplication` ▶
4. **web** 실행 (order-app 폴더에서):
   - Windows PowerShell
     ```powershell
     docker run --rm -p 3000:80 -v "${PWD}/web/html:/usr/share/nginx/html:ro" -v "${PWD}/web/templates:/etc/nginx/templates:ro" -e API_UPSTREAM=host.docker.internal:8080 nginx:1.27
     ```
   - Mac
     ```bash
     docker run --rm -p 3000:80 -v "$(pwd)/web/html:/usr/share/nginx/html:ro" -v "$(pwd)/web/templates:/etc/nginx/templates:ro" -e API_UPSTREAM=host.docker.internal:8080 nginx:1.27
     ```
5. 브라우저 **http://localhost:3000** → `demo / demo1234` 로그인 → 주문 → 상태가 "처리 중 → 완료"로 바뀌는지 확인
6. http://localhost:8989 (kafka-ui) → Topics → `order-created` 메시지 확인

## 테스트

DB·Kafka 없이 도는 단위 테스트만 있어요 → CI(Jenkins)에서 바로 돌릴 수 있어요.
```
cd order-api        # 또는 order-consumer
./gradlew test      # Windows: .\gradlew.bat test
./gradlew bootJar   # 결과물: build/libs/app.jar
```

## DevOps 스터디에서 직접 할 일 (앱에는 일부러 안 넣은 것)

- [ ] Dockerfile 3개 (order-api, order-consumer, web) — 멀티스테이지 빌드, non-root 사용자
- [ ] compose.yaml에 앱 3개 추가 (환경변수 주입, healthcheck, depends_on)
- [ ] Elastic APM Java 에이전트 연결 (`-javaagent`, `ELASTIC_APM_*` 환경변수) — 코드 수정 없음
- [ ] JSON 로그 켜기: `LOGGING_STRUCTURED_FORMAT_CONSOLE=ecs` 환경변수 (Spring Boot 3.4+ 기능, Filebeat가 바로 읽음)
- [ ] Nginx 접근 로그는 이미 JSON (`request_time`, `upstream_response_time` 포함)
- [ ] Jenkinsfile (test → bootJar → 이미지 빌드 → Trivy → push → manifest 갱신)
- [ ] Helm chart / K8s manifest (probe: `/actuator/health/liveness`, `/actuator/health/readiness`, `/nginx-health`)

## 일부러 남겨둔 개선 과제 (케이스 스터디 소재)

- **Transactional Outbox**: 커밋 후 Kafka 발행이 실패하면 주문이 PENDING에 머무름 → outbox 테이블 + 재발행
- 주문 API 레이트 리밋 (심화 트랙의 Envoy Rate Limit과 연결)
- 운영 환경에서 `management.endpoint.health.show-details`를 `when-authorized`로 변경
