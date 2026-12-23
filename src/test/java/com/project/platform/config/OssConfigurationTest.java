package com.project.platform.config;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.project.platform.properties.AliOssProperties;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;

class OssConfigurationTest {

    @Test
    void aliOssUtilCreationLogDoesNotExposeAccessKeys() {
        AliOssProperties properties = new AliOssProperties();
        properties.setEndpoint("oss-cn-shenzhen.aliyuncs.com");
        properties.setAccessKeyId("LTAI-test-access-key-id");
        properties.setAccessKeySecret("test-access-key-secret");
        properties.setBucketName("aliyun-database");

        Logger logger = (Logger) LoggerFactory.getLogger(OssConfiguration.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);

        try {
            new OssConfiguration().aliOssUtil(properties);
        } finally {
            logger.detachAppender(appender);
        }

        String messages = appender.list.stream()
                .map(ILoggingEvent::getFormattedMessage)
                .collect(Collectors.joining("\n"));

        assertFalse(messages.contains("LTAI-test-access-key-id"));
        assertFalse(messages.contains("test-access-key-secret"));
    }
}
