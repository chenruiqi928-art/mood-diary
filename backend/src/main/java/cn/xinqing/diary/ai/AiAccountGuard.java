package cn.xinqing.diary.ai;

import java.time.LocalDateTime;

import cn.xinqing.diary.user.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** 模型调用可能耗时数秒，完成时账号权限可能已经改变。 */
@Component
@RequiredArgsConstructor
public class AiAccountGuard {
    private final UserMapper userMapper;

    /** 加入已有的写回事务。停用后即使立即恢复，也不能使用旧版本继续提交。 */
    @Transactional
    public void check(long userId, String userVersion) {
        LocalDateTime current = userMapper.lockActiveUserVersion(userId);
        if (current == null || !current.toString().equals(userVersion)) {
            throw new AiAnalysisException(401, "登录已失效，请重新登录");
        }
    }
}
