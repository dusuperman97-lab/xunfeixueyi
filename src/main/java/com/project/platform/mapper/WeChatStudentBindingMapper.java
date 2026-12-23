package com.project.platform.mapper;

import com.project.platform.entity.WeChatStudentBinding;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.Instant;

@Mapper
public interface WeChatStudentBindingMapper {

    WeChatStudentBinding selectActiveByAppIdAndOpenId(@Param("appId") String appId,
                                                      @Param("openId") String openId);

    WeChatStudentBinding selectActiveByAppIdAndStudentId(@Param("appId") String appId,
                                                         @Param("studentId") Integer studentId);

    int insert(WeChatStudentBinding binding);

    int updateLastLogin(@Param("appId") String appId,
                        @Param("openId") String openId,
                        @Param("lastLoginTime") Instant lastLoginTime,
                        @Param("lastLoginIp") String lastLoginIp);
}
