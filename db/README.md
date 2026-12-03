# DB 준비 및 운영

MariaDB 기반 서버 중심 데이터 저장 구조이다. DB 연결은 서버에서 수행하며 클라이언트는 소켓을 이용한다.

## 초기 설정

서버 PC의 MariaDB 서비스를 실행하고 HeidiSQL 또는 SQL 클라이언트에서 관리자 계정으로 `db/schema.sql`을 실행한다. `CREATE TABLE IF NOT EXISTS`는 기존 테이블을 변경하지 않으므로 기존 DB는 백업 후 스키마를 비교한다.

전용 DB 계정을 로컬 접속 전용으로 생성한다. 다음은 예시이며 비밀번호 자리에는 실제로 사용할 강한 비밀번호를 로컬에서만 입력한다. 이미 계정이 있으면 기존 계정 설정과 권한을 확인한다.

```sql
CREATE USER 'battleship_server'@'localhost' IDENTIFIED BY 'REPLACE_WITH_PRIVATE_PASSWORD';
GRANT SELECT, INSERT, UPDATE ON battleship_dev.* TO 'battleship_server'@'localhost';
```

서버의 MariaDB는 loopback에 바인딩하고 방화벽에서 외부 TCP 3306을 차단한다. 스키마 생성에 사용한 관리자 계정을 애플리케이션에 제공하지 않는다.

## 테이블 (schema.sql 기준)

| 테이블 | 컬럼 | 설명 |
| --- | --- | --- |
| users | user_id | 계정 ID, PK, ASCII 대소문자 구분 |
| users | salt | 16바이트 비밀번호 salt |
| users | password_hash | 32바이트 비밀번호 해시 |
| game_results | game_id | UUID 문자열, PK |
| game_results | winner_id / loser_id | 승자와 패자 식별값 |
| game_results | duration_seconds | 경기 소요 시간(초) |
| game_results | total_turns | 전체 턴 수 |
| game_results | finished_at | 경기 종료 일시, DATETIME(6) |
| game_accounts | game_id / user_id | 경기와 실제 계정 연결, 복합 PK 및 FK |

`game_accounts`를 이용해 로그인 계정별 전적을 조회한다. `lan_login_tickets`는 현재 스키마에 포함되지 않는다. 사용자 비밀번호는 PBKDF2 기반 해싱(600,000회 반복)으로 저장한다.

## 서버 환경 변수

| 이름 | 설정 예시 | 적용 대상 |
| --- | --- | --- |
| BATTLESHIP_DB_URL | jdbc:mariadb://localhost:3306/battleship_dev | 두 서버 |
| BATTLESHIP_DB_USER | battleship_server | 두 서버 |
| BATTLESHIP_DB_PASSWORD | 로컬에서 입력 | 두 서버 |
| BATTLESHIP_TLS_KEYSTORE | 서버 PC의 server.p12 절대 경로 | AccountServer |
| BATTLESHIP_TLS_PASSWORD | 키 저장소 비밀번호 | AccountServer |

Eclipse 실행 설정의 Environment 탭 또는 `scripts/start-server.ps1`을 사용한다. Connector/J가 서버의 클래스패스에 있어야 한다.

## TLS 인증서 관리

서버의 PKCS12 키 저장소와 클라이언트에 포함된 `src/battleShip_Network/server.crt`는 동일한 인증서 쌍이어야 한다. 기존 시연 서버의 키 저장소를 안전하게 보존한다. 새 키 저장소를 만들면 공개 인증서도 교체하고 클라이언트를 다시 빌드·배포해야 한다. IP 변경만으로 인증서를 재발급할 필요는 없지만 인증서 유효기간을 확인한다.

개인 키, DB/TLS 비밀번호, 실제 회원 데이터 및 DB 덤프는 Git과 클라이언트 배포물에서 제외한다. TLS는 계정 연결에만 적용된다. PVP 계정 ID 검증과 봇 전적 제출에는 별도 신뢰 모델상의 한계가 있어 신뢰할 수 있는 LAN에서 사용한다.

## 전적 확인

```sql
SELECT * FROM game_results ORDER BY finished_at DESC LIMIT 10;
SELECT r.* FROM game_results r
JOIN game_accounts a ON a.game_id = r.game_id
WHERE a.user_id = 'TEST_ACCOUNT'
ORDER BY r.finished_at DESC;
```

봇 대전은 AccountServer, PVP는 GameServer에서 저장한다. 정상 종료와 항복 후 저장 및 재대전을 확인한다. 중간 연결 끊김을 정상 승패로 저장하는 정책은 별도로 검토해야 한다.
