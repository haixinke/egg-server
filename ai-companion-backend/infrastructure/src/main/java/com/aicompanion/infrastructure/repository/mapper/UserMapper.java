package com.aicompanion.infrastructure.repository.mapper;

import com.aicompanion.domain.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户Mapper接口
 *
 * @author AI Companion Team
 */
@Mapper
public interface UserMapper extends com.baomidou.mybatisplus.core.mapper.BaseMapper<User> {

    /**
     * 根据微信OpenID查询用户
     *
     * @param wechatOpenid 微信OpenID
     * @return 用户实体
     */
    @Select("SELECT * FROM t_user WHERE wechat_openid = #{wechatOpenid} AND status = 1")
    User selectByWechatOpenid(@Param("wechatOpenid") String wechatOpenid);

    /**
     * ✅ 根据用户名查询用户（Web端登录用）
     *
     * @param username 用户名
     * @return 用户实体，不存在则返回null
     */
    @Select("SELECT * FROM t_user WHERE username = #{username} AND status = 1")
    User selectByUsername(@Param("username") String username);

    /**
     * 根据微信UnionID查询用户列表
     *
     * @param unionid 微信UnionID
     * @return 用户列表
     */
    @Select("SELECT * FROM t_user WHERE unionid = #{unionid} AND status = 1")
    List<User> selectByUnionid(@Param("unionid") String unionid);

    /**
     * 根据微信OpenID或UnionID查询用户
     *
     * @param openid 微信OpenID
     * @param unionid 微信UnionID
     * @return 用户实体
     */
    @Select("SELECT * FROM t_user WHERE (wechat_openid = #{openid} OR unionid = #{unionid}) AND status = 1 LIMIT 1")
    User selectByOpenidOrUnionid(@Param("openid") String openid, @Param("unionid") String unionid);
}
