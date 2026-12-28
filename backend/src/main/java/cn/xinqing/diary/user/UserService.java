package cn.xinqing.diary.user;

import cn.xinqing.diary.user.dto.UpdateNicknameDTO;
import cn.xinqing.diary.user.vo.UserProfileVO;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import cn.xinqing.diary.user.dto.UpdatePasswordDTO;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 用户个人信息业务层
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    /**
     * 查询当前用户个人资料
     */
    public Optional<UserProfileVO> getProfile(Long userId) {

        // 根据用户ID查询用户
        SysUser user = userMapper.selectById(userId);

        // 检查用户是否存在以及账号是否正常
        if (user == null
                || !Integer.valueOf(1).equals(user.getStatus())) {

            return Optional.empty();
        }

        // 仅返回允许展示的信息
        UserProfileVO profile = new UserProfileVO();

        profile.setUsername(user.getUsername());
        profile.setNickname(user.getNickname());

        return Optional.of(profile);
    }

    /**
     * 修改当前用户昵称
     */
    @Transactional
    public Optional<UserProfileVO> updateNickname(
            Long userId,
            UpdateNicknameDTO dto
    ) {

        // 去除昵称首尾空白字符
        String nickname = dto.getNickname().strip();

        // 更新昵称
        userMapper.updateNickname(userId, nickname);

        // 返回最新的个人资料
        return getProfile(userId);
    }
    /**
     * 修改密码的业务处理结果
     */
    public enum PasswordResult {

        SUCCESS,

        USER_INVALID,

        OLD_PASSWORD_ERROR,

        SAME_PASSWORD,

        CONFLICT
    }

    /**
     * 修改当前用户密码
     */
    public PasswordResult updatePassword(
            Long userId,
            UpdatePasswordDTO dto
    ) {

        // 1. 查询当前用户
        SysUser user = userMapper.selectById(userId);

        // 2. 判断用户是否存在以及账号状态
        if (user == null
                || !Integer.valueOf(1).equals(user.getStatus())) {

            return PasswordResult.USER_INVALID;
        }

        // 3. 校验原密码是否正确
        if (!passwordEncoder.matches(
                dto.getOldPassword(),
                user.getPassword()
        )) {

            return PasswordResult.OLD_PASSWORD_ERROR;
        }

        // 4. 判断新旧密码是否相同
        if (dto.getOldPassword().equals(dto.getNewPassword())) {

            return PasswordResult.SAME_PASSWORD;
        }

        // 5. 对新密码进行哈希处理
        String encodedPassword =
                passwordEncoder.encode(dto.getNewPassword());

        // 6. 更新数据库中的密码和凭证版本
        int rows = userMapper.updatePassword(
                userId,
                encodedPassword,
                user.getUpdateTime()
        );

        // 7. 判断是否发生并发修改
        if (rows == 0) {
            return PasswordResult.CONFLICT;
        }

        return PasswordResult.SUCCESS;
    }
}