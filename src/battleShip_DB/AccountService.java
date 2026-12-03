//기존에 구현한 DAO를 서버에서 사용할 수 있도록 하나로 묶어 주는 역할
package battleShip_DB;

import java.sql.SQLException;
import java.util.List;
import battleShip_DTOs.GameResult;

/**
 * 서버에서 회원 정보와 개인 전적을 관리하는 클래스.
 * 로그인 티켓을 사용하지 않는다.
 */
public final class AccountService {

    private final UserDao users = new UserDao();
    private final GameResultDao results = new GameResultDao();

    // 회원가입
    public void register(String id, char[] password)
            throws SQLException {
        users.register(id, password);
    }

    // 로그인 및 계정 인증
    public String login(String id, char[] password)
            throws SQLException {
        return users.login(id, password);
    }

    // 인증된 계정의 최근 전적 조회
    public List<GameResult> getHistory(String accountId)
            throws SQLException {
        return results.findForAccount(accountId, 50);
    }
    public void saveBotMatch(battleShip_DTOs.GameResult result, String accountId, String localSlot)
            throws java.sql.SQLException {
        new GameResultDao().saveBotMatch(result, accountId, localSlot);
    }
}
