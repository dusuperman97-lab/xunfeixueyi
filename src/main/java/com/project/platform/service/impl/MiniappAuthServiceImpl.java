package com.project.platform.service.impl;

import com.project.platform.dto.CurrentUserDTO;
import com.project.platform.dto.miniapp.MiniappBindStudentRequest;
import com.project.platform.dto.miniapp.MiniappLoginResponse;
import com.project.platform.dto.miniapp.MiniappWechatLoginRequest;
import com.project.platform.dto.miniapp.WeChatSessionDTO;
import com.project.platform.entity.MiniappBindTicket;
import com.project.platform.entity.Student;
import com.project.platform.entity.WeChatStudentBinding;
import com.project.platform.exception.CustomException;
import com.project.platform.mapper.MiniappBindTicketMapper;
import com.project.platform.mapper.StudentMapper;
import com.project.platform.mapper.WeChatStudentBindingMapper;
import com.project.platform.properties.MiniappWechatProperties;
import com.project.platform.service.StudentService;
import com.project.platform.service.miniapp.MiniappAuthService;
import com.project.platform.service.miniapp.MiniappRateLimiter;
import com.project.platform.service.miniapp.WeChatCodeSessionClient;
import com.project.platform.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class MiniappAuthServiceImpl implements MiniappAuthService {

    private final MiniappWechatProperties properties;
    private final WeChatCodeSessionClient codeSessionClient;
    private final WeChatStudentBindingMapper bindingMapper;
    private final MiniappBindTicketMapper bindTicketMapper;
    private final StudentMapper studentMapper;
    private final StudentService studentService;
    private final MiniappRateLimiter rateLimiter;
    private final Clock clock;

    @Autowired
    public MiniappAuthServiceImpl(MiniappWechatProperties properties,
                                  WeChatCodeSessionClient codeSessionClient,
                                  WeChatStudentBindingMapper bindingMapper,
                                  MiniappBindTicketMapper bindTicketMapper,
                                  StudentMapper studentMapper,
                                  StudentService studentService,
                                  MiniappRateLimiter rateLimiter) {
        this(properties, codeSessionClient, bindingMapper, bindTicketMapper, studentMapper,
                studentService, rateLimiter, Clock.systemUTC());
    }

    public MiniappAuthServiceImpl(MiniappWechatProperties properties,
                                  WeChatCodeSessionClient codeSessionClient,
                                  WeChatStudentBindingMapper bindingMapper,
                                  MiniappBindTicketMapper bindTicketMapper,
                                  StudentMapper studentMapper,
                                  StudentService studentService,
                                  MiniappRateLimiter rateLimiter,
                                  Clock clock) {
        this.properties = properties;
        this.codeSessionClient = codeSessionClient;
        this.bindingMapper = bindingMapper;
        this.bindTicketMapper = bindTicketMapper;
        this.studentMapper = studentMapper;
        this.studentService = studentService;
        this.rateLimiter = rateLimiter;
        this.clock = clock;
    }

    @Override
    public MiniappLoginResponse wechatLogin(MiniappWechatLoginRequest request, String clientIp) {
        String code = request == null ? null : request.getCode();
        requireText(code, "微信登录 code 不能为空");
        rateLimiter.check("WECHAT_LOGIN", clientIp);
        WeChatSessionDTO session = codeSessionClient.exchange(code);
        requireText(session.getOpenId(), "微信登录响应无效，请重试");

        WeChatStudentBinding binding =
                bindingMapper.selectActiveByAppIdAndOpenId(properties.getAppId(), session.getOpenId());
        if (binding != null) {
            bindingMapper.updateLastLogin(properties.getAppId(), session.getOpenId(), clock.instant(), clientIp);
            CurrentUserDTO currentUser = currentUser(binding.getStudentId());
            return bound(currentUser);
        }
        MiniappBindTicket ticket = createBindTicket(session);
        bindTicketMapper.insert(ticket);
        MiniappLoginResponse response = new MiniappLoginResponse();
        response.setLoginState("UNBOUND");
        response.setBindRequired(true);
        response.setBindTicket(ticket.getTicket());
        response.setBindTicketExpiresAt(ticket.getExpiresAt());
        return response;
    }

    @Override
    public MiniappLoginResponse bindStudent(MiniappBindStudentRequest request, String clientIp) {
        requireText(request == null ? null : request.getBindTicket(), "绑定票据不能为空");
        requireText(request.getUsername(), "学生账号不能为空");
        requireText(request.getPassword(), "学生密码不能为空");
        rateLimiter.check("BIND_STUDENT", clientIp + ":" + request.getUsername());

        MiniappBindTicket ticket = bindTicketMapper.selectByTicket(request.getBindTicket());
        validateTicket(ticket);
        CurrentUserDTO currentUser = studentService.login(request.getUsername(), request.getPassword());
        currentUser.setType("STUDENT");

        WeChatStudentBinding openBinding =
                bindingMapper.selectActiveByAppIdAndOpenId(properties.getAppId(), ticket.getOpenId());
        if (openBinding != null && !currentUser.getId().equals(openBinding.getStudentId())) {
            throw new CustomException(HttpStatus.CONFLICT, "该微信账号已绑定其他学生账号");
        }
        WeChatStudentBinding studentBinding =
                bindingMapper.selectActiveByAppIdAndStudentId(properties.getAppId(), currentUser.getId());
        if (studentBinding != null && !ticket.getOpenId().equals(studentBinding.getOpenId())) {
            throw new CustomException(HttpStatus.CONFLICT, "该学生账号已绑定其他微信，请先解绑或联系管理员");
        }
        if (openBinding == null && studentBinding == null) {
            WeChatStudentBinding binding = new WeChatStudentBinding();
            binding.setAppId(properties.getAppId());
            binding.setOpenId(ticket.getOpenId());
            binding.setUnionId(ticket.getUnionId());
            binding.setStudentId(currentUser.getId());
            binding.setBindStatus("BOUND");
            binding.setBindTime(clock.instant());
            binding.setLastLoginTime(clock.instant());
            binding.setLastLoginIp(clientIp);
            binding.setCreatedAt(clock.instant());
            binding.setUpdatedAt(clock.instant());
            bindingMapper.insert(binding);
        }
        bindTicketMapper.consume(ticket.getTicket(), clock.instant());
        return bound(currentUser);
    }

    private MiniappBindTicket createBindTicket(WeChatSessionDTO session) {
        MiniappBindTicket ticket = new MiniappBindTicket();
        ticket.setTicket(UUID.randomUUID().toString().replace("-", ""));
        ticket.setAppId(properties.getAppId());
        ticket.setOpenId(session.getOpenId());
        ticket.setUnionId(session.getUnionId());
        ticket.setCreatedAt(clock.instant());
        ticket.setExpiresAt(clock.instant().plusSeconds(Math.max(60, properties.getBindTicketTtlSeconds())));
        return ticket;
    }

    private void validateTicket(MiniappBindTicket ticket) {
        if (ticket == null) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "绑定票据无效，请重新微信登录");
        }
        if (ticket.getConsumedAt() != null) {
            throw new CustomException(HttpStatus.CONFLICT, "绑定票据已使用，请重新微信登录");
        }
        if (ticket.getExpiresAt() == null || !ticket.getExpiresAt().isAfter(clock.instant())) {
            throw new CustomException(HttpStatus.BAD_REQUEST, "绑定票据已过期，请重新微信登录");
        }
    }

    private CurrentUserDTO currentUser(Integer studentId) {
        Student student = studentMapper.selectById(studentId);
        if (student == null) {
            throw new CustomException(HttpStatus.NOT_FOUND, "绑定的学生账号不存在");
        }
        CurrentUserDTO currentUser = new CurrentUserDTO();
        currentUser.setId(student.getId());
        currentUser.setUsername(student.getUsername());
        currentUser.setNickname(student.getUsername());
        currentUser.setAvatarUrl(student.getAvatarUrl());
        currentUser.setTel(student.getTel());
        currentUser.setEmail(student.getEmail());
        currentUser.setType("STUDENT");
        return currentUser;
    }

    private MiniappLoginResponse bound(CurrentUserDTO currentUser) {
        MiniappLoginResponse response = new MiniappLoginResponse();
        response.setLoginState("BOUND");
        response.setBindRequired(false);
        response.setCurrentUser(currentUser);
        response.setToken(JwtUtils.generateToken(currentUser));
        return response;
    }

    private static void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new CustomException(HttpStatus.BAD_REQUEST, message);
        }
    }
}
