package cn.xinqing.diary.user;

import java.time.LocalDateTime;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 用户数据访问层
 */
@Mapper
public interface UserMapper extends BaseMapper<SysUser> {
    /** 模型返回后读取最新账号版本。写回事务内锁定账号，避免检查后又被停用。 */
    @Select("""
            SELECT update_time FROM sys_user
            WHERE id = #{id} AND status = 1 AND role = 'USER' FOR UPDATE
            """)
    LocalDateTime lockActiveUserVersion(@Param("id") long id);

    /**
     * 修改用户昵称
     * 保留原更新时间，避免当前JWT失效
     */
    @Update("""
            UPDATE sys_user
            SET nickname = #{nickname},
                update_time = update_time
            WHERE id = #{userId}
            AND status = 1
            """)
    int updateNickname(@Param("userId") Long userId, @Param("nickname") String nickname);

    /**
     * 修改用户密码并更新凭证版本
     * 使用原更新时间防止并发修改覆盖
     */
    @Update("""
            UPDATE sys_user
            SET password = #{password},
                update_time = GREATEST(
                    CURRENT_TIMESTAMP(6),
                    TIMESTAMPADD(MICROSECOND, 1, update_time)
                )
            WHERE id = #{userId}
            AND status = 1
            AND update_time = #{oldUpdateTime}
            """)
    int updatePassword(@Param("userId") Long userId, @Param("password") String password,
            @Param("oldUpdateTime") LocalDateTime oldUpdateTime);

}
