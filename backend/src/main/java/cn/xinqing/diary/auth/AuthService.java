package cn.xinqing.diary.auth;

import cn.xinqing.diary.auth.dto.RegisterDTO;
import cn.xinqing.diary.user.SysUser;
import cn.xinqing.diary.user.UserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import cn.xinqing.diary.auth.dto.LoginDTO;
import cn.xinqing.diary.auth.vo.LoginVO;
import java.util.Optional;

/**
 * 用户认证业务层
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    /**
     * 用户注册
     * @return 注册成功返回 true，用户名重复返回 false
     */
    public boolean register(RegisterDTO dto) {

        // 1. 查询用户名是否已经存在
        LambdaQueryWrapper<SysUser> wrapper =
                new LambdaQueryWrapper<>();

        wrapper.eq(SysUser::getUsername, dto.getUsername());

        if (userMapper.selectCount(wrapper) > 0) {
            return false;
        }

        // 2. 创建用户对象
        SysUser user = new SysUser();

        user.setUsername(dto.getUsername());
        user.setNickname(dto.getNickname());

        // 3. 对密码进行哈希处理
        user.setPassword(passwordEncoder.encode(dto.getPassword()));

        // 4. 注册用户固定为普通用户，账号默认启用
        user.setRole("USER");
        user.setStatus(1);

        // 5. 保存用户，处理并发注册导致的用户名重复
        try {
            userMapper.insert(user);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }
    /**
     * 用户登录
     * @return 登录成功返回用户信息，失败返回空结果
     */
    public Optional<LoginVO> login(LoginDTO dto) {

        // 1. 根据用户名查询用户
        LambdaQueryWrapper<SysUser> wrapper =
                new LambdaQueryWrapper<>();

        wrapper.eq(SysUser::getUsername, dto.getUsername());

        SysUser user = userMapper.selectOne(wrapper);

        // 2. 检查用户是否存在、密码是否正确、账号是否启用
        if (user == null
                || !passwordEncoder.matches(
                        dto.getPassword(), user.getPassword())
                || !Integer.valueOf(1).equals(user.getStatus())) {

            return Optional.empty();
        }

        // 3. 生成 JWT 令牌
        String token = jwtService.issue(
                user.getId(),
                user.getUpdateTime()
        );

        // 4. 封装登录成功后返回的数据
        LoginVO loginVO = new LoginVO(
                token,
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getRole()
        );

        // 5. 返回登录结果
        return Optional.of(loginVO);
    }
    /**
     * 用户退出登录
     */
    public void logout(String tokenId) {

        // 撤销本次登录的令牌
        jwtService.revoke(tokenId);
    }
}