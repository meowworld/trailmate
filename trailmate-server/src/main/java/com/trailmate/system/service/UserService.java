package com.trailmate.system.service;

import com.trailmate.system.entity.SysUser;

/**
 * 用户持久化服务：封装账号查询、密码哈希落库与登录审计记录。
 */
public interface UserService {

    /**
     * 按登录名查询用户。
     *
     * @param username 登录名
     * @return 匹配用户；不存在时返回 {@code null}
     */
    SysUser getByUsername(String username);

    /**
     * 按用户主键查询用户。
     *
     * @param id 用户主键
     * @return 匹配用户；不存在时返回 {@code null}
     */
    SysUser getById(Long id);

    /**
     * 创建启用状态的用户，并仅持久化 BCrypt 密码哈希。
     *
     * @param username    登录名
     * @param rawPassword 明文密码，仅在方法内部完成哈希
     * @param nickname    昵称；为空时回退为登录名
     * @return 已写入数据库的用户实体
     */
    SysUser createUser(String username, String rawPassword, String nickname);

    /**
     * 更新用户最近一次成功登录时间。
     *
     * @param userId 用户主键
     */
    void updateLastLoginTime(Long userId);

    /**
     * 写入一条登录审计记录，不保存密码或访问令牌。
     *
     * @param userId   用户主键；用户不存在时可传 {@code null}
     * @param username 尝试登录的账号名
     * @param ip       客户端 IP
     * @param success  是否登录成功
     * @param reason   失败原因；成功时传 {@code null}
     */
    void recordLoginLog(Long userId, String username, String ip, boolean success, String reason);
}
