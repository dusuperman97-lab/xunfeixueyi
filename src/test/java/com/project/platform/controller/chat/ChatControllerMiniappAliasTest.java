package com.project.platform.controller.chat;

import com.project.platform.agents.config.utils.Tools;
import com.project.platform.service.ChatSessionService;
import com.project.platform.vo.ResponseVO;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ChatControllerMiniappAliasTest {

    @Test
    void miniappRenameAliasDelegatesToExistingTitleUpdateFlow() {
        ChatController controller = new ChatController();
        Tools tools = mock(Tools.class);
        ChatSessionService chatSessionService = mock(ChatSessionService.class);
        ReflectionTestUtils.setField(controller, "tools", tools);
        ReflectionTestUtils.setField(controller, "chatSessionService", chatSessionService);
        when(tools.getCurrentUserId()).thenReturn("9");
        when(chatSessionService.findByMemoryIdAndUserId("9_miniapp_abc", "9")).thenReturn(new com.project.platform.agents.entry.ChatMessages());

        ResponseVO<Void> response = controller.renameSessionAlias("9_miniapp_abc", "新的标题");

        assertEquals(200, response.getCode());
        verify(chatSessionService).updateSessionTitle("9_miniapp_abc", "9", "新的标题");
    }
}
