package cn.xinqing.diary.ai;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import cn.xinqing.diary.user.UserMapper;

/** 模型返回时的权限检查，无需数据库或在线模型。 */
class AiAccountGuardTest {
    private final UserMapper users = mock(UserMapper.class);
    private final AiAccountGuard guard = new AiAccountGuard(users);
    private final LocalDateTime version = LocalDateTime.of(2026, 12, 24, 9, 30, 0, 123456000);

    @Test
    void acceptsUnchangedAccount() {
        when(users.lockActiveUserVersion(1L)).thenReturn(version);
        assertDoesNotThrow(() -> guard.check(1L, version.toString()));
    }

    @Test
    void rejectsInactiveOrMissingAccount() {
        // 查询不到有效普通账号时，旧请求不得继续写入。
        when(users.lockActiveUserVersion(1L)).thenReturn(null);
        assertUnauthorized();
    }

    @Test
    void rejectsOldVersionEvenAfterReactivation() {
        // 模拟停用再启用后数据库版本推进一微秒。
        when(users.lockActiveUserVersion(1L)).thenReturn(version.plusNanos(1000));
        assertUnauthorized();
    }

    private void assertUnauthorized() {
        AiAnalysisException error = assertThrows(AiAnalysisException.class,
                () -> guard.check(1L, version.toString()));
        assertEquals(401, error.getCode());
    }
}
