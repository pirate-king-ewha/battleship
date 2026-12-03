# Battleship — 해적왕

Java Swing 기반 턴제 배틀쉽 게임. 봇 대전과 같은 LAN에서의 2인 PVP, 회원가입·로그인·개인 전적 조회를 지원한다.

## 팀원용 실행 (Windows)

1. 서버 담당자가 MariaDB, AccountServer, GameServer를 실행한다.
2. 같은 공유기에 연결하고 `Battleship-Windows.zip`을 압축 해제한다.
3. `Battleship/Battleship.exe`를 실행하고 서버 담당자의 현재 IPv4 주소를 입력한다. 서버 PC에서 직접 플레이하면 `127.0.0.1`을 사용한다.
4. 회원가입 또는 로그인 후 게임을 시작한다. `app`, `runtime` 폴더는 exe와 함께 유지한다.

Windows용 app-image에는 Java 런타임이 포함된다. 클라이언트 PC에 MariaDB, HeidiSQL, Eclipse 또는 별도 Java 설치가 필요하지 않다. 일반 `client.jar` 실행에는 해당 JAR 및 의존성과 호환되는 Java가 필요하다 (`java -jar client.jar`).

## 시스템 구조

```text
Windows client / Swing client
   |-- TCP 5000 --> GameServer    --> MariaDB (JDBC)
   +-- TLS 5001 --> AccountServer --> MariaDB (JDBC)
```

- AccountServer: 회원가입, 로그인, 개인 전적 조회, 봇 경기 저장.
- GameServer: PVP 진행 및 종료 시 전적 저장, 재대전, 연결 종료 처리.
- MariaDB: 서버 PC에서만 접근하도록 설정한다. 클라이언트에 DB 자격 증명을 배포하지 않는다.
- 계정 통신에는 TLS 인증서 고정을 적용한다. PVP 통신 자체는 TLS가 아니며 계정 ID 확인이 인증된 계정 세션과 암호학적으로 연결되지는 않는다. 신뢰할 수 있는 LAN에서만 시연한다. 인터넷 공개용 보안 구성은 아니다.

## 서버 실행 (Windows)

1. [DB 준비 가이드](db/README.md)에 따라 MariaDB와 DB 계정, TLS 키 저장소를 준비한다.
2. `account-server.jar`, `game-server.jar`를 같은 배포 폴더에 둔다. 두 JAR에 호환되는 Java를 설치한다. 현재 개발 설정은 Java 21을 대상으로 하며 실제 배포 JAR의 버전도 확인한다.
3. `scripts/start-server.ps1`, `scripts/start-server.bat`을 해당 배포 폴더에 복사한다. PowerShell에서 그 폴더로 이동해 다음을 실행한다.

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
.\start-server.ps1
```

DB URL, 사용자, 비밀번호, TLS 키 저장소 경로와 비밀번호를 입력한다. 비밀번호는 화면에 표시하지 않는다. 또는 신뢰할 수 있는 로컬 스크립트인지 검토 후 `start-server.bat`을 실행한다. Enter를 누르면 이 스크립트가 시작한 서버 프로세스만 종료한다.

4. Windows 방화벽의 신뢰할 수 있는 Private LAN에서 TCP 5000/5001을 허용하고 3306은 외부에 열지 않는다. 공유기 포트 포워딩은 하지 않는다. `ipconfig`로 현재 서버 IPv4를 확인한다.
5. 서버 실행 로그 및 포트 상태를 확인한다.

```powershell
Get-NetTCPConnection -LocalPort 5000,5001 -State Listen
```

## 개발 및 배포

Eclipse에서 프로젝트를 가져오고 MariaDB Connector/J를 클래스패스에 추가한다. Java Compiler 설정은 21 및 release 옵션을 확인한다. 실행 구성은 MainFrame, `battleShip_Network.AccountServer` (LAN 실행 인수 `0.0.0.0`), `battleShip_Network.GameServer`를 사용한다. 서버에는 DB 환경 변수를, AccountServer에는 TLS 환경 변수도 설정한다.

Runnable JAR Export에서 필요한 라이브러리를 JAR에 포함하여 `client.jar`, `account-server.jar`, `game-server.jar`를 만든다. `client.jar`에 `battleShip_Network/server.crt`가 포함되어야 한다. 개인 키는 절대 포함하지 않는다.

JDK의 jpackage를 사용하여 Windows에서 클라이언트만 패키징한다 (새 빈 출력 경로 사용).

```bash
mkdir -p package-input release
cp client.jar package-input/
jpackage --type app-image --name Battleship --input package-input --main-jar client.jar --dest release --app-version 1.0.0
```

`release/Battleship` 전체를 압축하여 전달한다. 다른 OS/CPU 아키텍처용 배포는 별도 제작 및 검증이 필요하다.

## 장애 대응

- 서버 접속 실패: 같은 LAN인지, IP와 포트 5000/5001, 방화벽, 서버 로그를 확인한다.
- 인증서 오류: 서버 키 저장소가 클라이언트의 공개 인증서와 일치하고 유효기간 내인지 확인한다.
- 접속 인원 초과: 기존 PVP 세션이 종료되었는지 확인한다. 경기 종료와 재대전은 연결을 유지하고 홈 복귀 또는 창 닫기는 PVP 연결을 정리한다.
- 연결 오류: 양쪽의 로그를 함께 확인한다. 일시적인 연결 끊김에 대한 자동 재접속은 제공하지 않는다.
