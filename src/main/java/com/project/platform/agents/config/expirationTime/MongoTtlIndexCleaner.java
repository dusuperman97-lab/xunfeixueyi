package com.project.platform.agents.config.expirationTime;

import com.mongodb.client.MongoCollection;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

/**
 * 启动时清理 messages 集合上遗留的 TTL 索引。
 *
 * <p>历史版本中为 expirationTime 字段创建了 TTL 索引，MongoDB 会自动删除过期聊天消息。
 * 现在不再需要该清理功能，故在应用启动时检查并移除该索引，使历史消息得以长期保留。
 *
 * <p>该逻辑为幂等操作：索引不存在时会安全跳过，不会导致启动失败。
 */
@Slf4j
@Component
public class MongoTtlIndexCleaner implements CommandLineRunner {

    private static final String COLLECTION_NAME = "messages";
    private static final String INDEX_FIELD = "expirationTime";

    @Autowired
    private MongoTemplate mongoTemplate;

    @Override
    public void run(String... args) {
        log.info("=== 开始检查并清理 messages 集合的 TTL 索引");
        try {
            MongoCollection<Document> collection = mongoTemplate.getCollection(COLLECTION_NAME);
            boolean exists = false;
            for (Document index : collection.listIndexes()) {
                Document key = index.get("key", Document.class);
                if (key != null && key.containsKey(INDEX_FIELD)) {
                    exists = true;
                    break;
                }
            }

            if (!exists) {
                log.info("=== 未发现 expirationTime 的 TTL 索引，无需清理");
                return;
            }

            // TTL 索引的默认名称为 "字段名_1"，这里按字段名删除以兼容不同命名
            collection.dropIndex(INDEX_FIELD + "_1");
            log.info("=== TTL 索引清理成功，过期聊天消息将不再被自动删除");
        } catch (Exception e) {
            // 索引清理失败不应阻断应用启动，仅记录告警
            log.warn("=== 清理 TTL 索引失败（不影响应用启动）", e);
        }
    }
}
