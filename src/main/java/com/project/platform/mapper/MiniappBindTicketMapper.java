package com.project.platform.mapper;

import com.project.platform.entity.MiniappBindTicket;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.Instant;

@Mapper
public interface MiniappBindTicketMapper {

    MiniappBindTicket selectByTicket(@Param("ticket") String ticket);

    int insert(MiniappBindTicket ticket);

    int consume(@Param("ticket") String ticket, @Param("consumedAt") Instant consumedAt);
}
