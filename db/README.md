# 경기 결과 저장·조회

## Eclipse에서 실행

1. 이 저장소의 Java 21 프로젝트에 src/battleShip_DB 폴더를 같은 경로로 복사한다. 프로젝트를 선택하고 F5를 눌러 새 파일을 표시한다.
2. 개발 DB를 처음 준비하는 팀원은 HeidiSQL에서 db/schema.sql을 실행한다. 이미 game_results를 만든 경우 SHOW CREATE TABLE battleship_dev.game_results; 결과를 schema.sql과 비교한다. 기존 테이블 구조는 이 스크립트로 갱신되지 않는다.
3. [MariaDB Connector/J](https://mariadb.com/downloads/connectors/connectors-data-access/java8-connector)에서 3.x 드라이버 JAR를 내려받는다. Eclipse에서 Run → Run Configurations → Java Application에 새 실행 설정을 만들고 Project에 battleship, Main class에 battleShip_DB.DatabaseDemo를 지정한다.
4. 해당 실행 설정의 Dependencies (또는 Classpath) 탭에서 Classpath Entries 또는 User Entries를 선택하고 Add External JARs로 드라이버를 추가한다.
5. Environment 탭의 Add로 아래 세 값을 입력하고 Apply를 누른다. 각자 HeidiSQL에서 접속하는 개발 서버의 값을 사용한다.

| Name | Value 예시 또는 입력 방법 |
| --- | --- |
| BATTLESHIP_DB_URL | jdbc:mariadb://localhost:3306/battleship_dev (개발 서버 주소와 포트로 변경) |
| BATTLESHIP_DB_USER | HeidiSQL에 접속하는 계정 |
| BATTLESHIP_DB_PASSWORD | 해당 계정의 비밀번호 |

6. Run을 누르면 콘솔에 연결 확인 값 1과 최근 경기 목록이 나온다. 빈 테이블이면 목록 제목까지만 나온다.
7. 샘플 저장은 개발 DB에서 실행한다. Arguments 탭의 Program arguments에 sample을 입력하고 실행한다. 실행할 때마다 한 경기가 추가된다. 출력된 경기 ID와 승자 player1, 패자 player2, 180초, 12턴을 확인한다. 이후 sample을 지우고 다시 실행해 같은 기록을 조회한다.

HeidiSQL에서도 방금 출력된 ID로 확인할 수 있다.

~~~sql
SELECT * FROM battleship_dev.game_results
WHERE game_id = '여기에 콘솔에 나온 경기 ID 입력';
~~~

## 게임 로직과 연결할 메서드

GameResultDao.save(GameResult)는 전달받은 경기 ID를 그대로 저장한다. 같은 ID로 두 번 저장하면 기본 키 제약으로 두 번째 INSERT가 실패하며 기존 행이 유지된다. findRecent(10)은 최근 종료 시각 순으로 최대 10건을 반환한다. DB 연결 실패 등 SQL 오류는 호출부에 SQLException으로 전달한다.

실제 게임 종료 시 저장을 호출할 위치와 플레이어 ID·닉네임 정책은 메인 로직 담당자와 협의한다. DatabaseDemo의 UUID는 연습용 경기에서만 생성한다.
