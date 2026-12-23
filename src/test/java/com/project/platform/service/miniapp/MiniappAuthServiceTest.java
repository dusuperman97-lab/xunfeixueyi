package com.project.platform.service.miniapp;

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
import com.project.platform.service.impl.MiniappAuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MiniappAuthServiceTest {

    @Mock
    WeChatCodeSessionClient codeSessionClient;
    @Mock
    WeChatStudentBindingMapper bindingMapper;
    @Mock
    MiniappBindTicketMapper bindTicketMapper;
    @Mock
    StudentMapper studentMapper;
    @Mock
    StudentService studentService;
    @Mock
    MiniappRateLimiter rateLimiter;

    MiniappAuthServiceImpl service;

    @BeforeEach
    void setUp() {
        MiniappWechatProperties properties = new MiniappWechatProperties();
        properties.setAppId("wx-test-app");
        properties.setAppSecret("server-side-secret");
        properties.setBindTicketTtlSeconds(300);
        service = new MiniappAuthServiceImpl(
                properties,
                codeSessionClient,
                bindingMapper,
                bindTicketMapper,
                studentMapper,
                studentService,
                rateLimiter,
                Clock.fixed(Instant.parse("2026-07-30T10:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void unboundWechatLoginCreatesShortLivedBindTicketWithoutToken() {
        when(codeSessionClient.exchange("wx-code"))
                .thenReturn(new WeChatSessionDTO("open-1", "union-1", "session-key"));

        MiniappLoginResponse response = service.wechatLogin(
                new MiniappWechatLoginRequest("wx-code"), "127.0.0.1");

        assertEquals("UNBOUND", response.getLoginState());
        assertTrue(response.isBindRequired());
        assertNotNull(response.getBindTicket());
        assertNull(response.getToken());
        ArgumentCaptor<MiniappBindTicket> ticketCaptor = ArgumentCaptor.forClass(MiniappBindTicket.class);
        verify(bindTicketMapper).insert(ticketCaptor.capture());
        assertEquals("wx-test-app", ticketCaptor.getValue().getAppId());
        assertEquals("open-1", ticketCaptor.getValue().getOpenId());
        assertEquals(Instant.parse("2026-07-30T10:05:00Z"), ticketCaptor.getValue().getExpiresAt());
    }

    @Test
    void boundWechatLoginReturnsSystemTokenAndCurrentStudent() {
        when(codeSessionClient.exchange("wx-code"))
                .thenReturn(new WeChatSessionDTO("open-1", "union-1", "session-key"));
        WeChatStudentBinding binding = new WeChatStudentBinding();
        binding.setStudentId(9);
        binding.setOpenId("open-1");
        when(bindingMapper.selectActiveByAppIdAndOpenId("wx-test-app", "open-1")).thenReturn(binding);
        Student student = new Student();
        student.setId(9);
        student.setUsername("alice");
        student.setAvatarUrl("avatar.png");
        when(studentMapper.selectById(9)).thenReturn(student);

        MiniappLoginResponse response = service.wechatLogin(
                new MiniappWechatLoginRequest("wx-code"), "127.0.0.1");

        assertEquals("BOUND", response.getLoginState());
        assertEquals(false, response.isBindRequired());
        assertNotNull(response.getToken());
        assertEquals(9, response.getCurrentUser().getId());
        assertEquals("STUDENT", response.getCurrentUser().getType());
        verify(bindingMapper).updateLastLogin("wx-test-app", "open-1", Instant.parse("2026-07-30T10:00:00Z"), "127.0.0.1");
    }

    @Test
    void bindStudentConsumesTicketAndRejectsDuplicateStudentBinding() {
        MiniappBindTicket ticket = ticket("ticket-1", false, Instant.parse("2026-07-30T10:05:00Z"));
        when(bindTicketMapper.selectByTicket("ticket-1")).thenReturn(ticket);
        CurrentUserDTO currentUser = new CurrentUserDTO();
        currentUser.setId(9);
        currentUser.setUsername("alice");
        when(studentService.login("alice", "secret")).thenReturn(currentUser);
        WeChatStudentBinding existing = new WeChatStudentBinding();
        existing.setOpenId("other-open");
        existing.setStudentId(9);
        when(bindingMapper.selectActiveByAppIdAndStudentId("wx-test-app", 9)).thenReturn(existing);

        CustomException error = assertThrows(CustomException.class, () -> service.bindStudent(
                new MiniappBindStudentRequest("ticket-1", "alice", "secret"), "127.0.0.1"));

        assertEquals("该学生账号已绑定其他微信，请先解绑或联系管理员", error.getMessage());
    }

    @Test
    void bindStudentRejectsExpiredOrReplayedTicket() {
        when(bindTicketMapper.selectByTicket("expired"))
                .thenReturn(ticket("expired", false, Instant.parse("2026-07-30T09:59:59Z")));
        when(bindTicketMapper.selectByTicket("consumed"))
                .thenReturn(ticket("consumed", true, Instant.parse("2026-07-30T10:05:00Z")));

        assertEquals("绑定票据已过期，请重新微信登录", assertThrows(CustomException.class, () -> service.bindStudent(
                new MiniappBindStudentRequest("expired", "alice", "secret"), "127.0.0.1")).getMessage());
        assertEquals("绑定票据已使用，请重新微信登录", assertThrows(CustomException.class, () -> service.bindStudent(
                new MiniappBindStudentRequest("consumed", "alice", "secret"), "127.0.0.1")).getMessage());
    }

    private MiniappBindTicket ticket(String ticket, boolean consumed, Instant expiresAt) {
        MiniappBindTicket bindTicket = new MiniappBindTicket();
        bindTicket.setTicket(ticket);
        bindTicket.setAppId("wx-test-app");
        bindTicket.setOpenId("open-1");
        bindTicket.setUnionId("union-1");
        bindTicket.setExpiresAt(expiresAt);
        bindTicket.setConsumedAt(consumed ? Instant.parse("2026-07-30T10:00:00Z") : null);
        return bindTicket;
    }
}
