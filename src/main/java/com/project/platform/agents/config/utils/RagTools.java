package com.project.platform.agents.config.utils;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.pinecone.PineconeEmbeddingStore;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
@Slf4j
public class RagTools {

    @Value("${pinecone_key}")
    String pineconeKey;

    @Resource
    private EmbeddingModel qwenEmbeddingModel;

    @Resource
    private EmbeddingModel ollamaEmbeddingModel;

    /**
     * PineconeEmbeddingStore 实例缓存（按 namespace 隔离）
     * <p>
     * 避免每次检索请求都创建新的客户端实例，
     * 复用底层 HTTP 连接池，减少 GC 压力。
     */
    private final ConcurrentMap<String, PineconeEmbeddingStore> storeCache = new ConcurrentHashMap<>();

    /**
     * Pinecone index host 缓存（通过 describe_index API 获取）
     */
    private volatile String cachedIndexHost;

    public EmbeddingStore<TextSegment> getEmbeddingStore(String namespace) {
        return storeCache.computeIfAbsent(namespace, ns -> {
            log.info("创建并缓存 PineconeEmbeddingStore: namespace={}", ns);
            return PineconeEmbeddingStore.builder()
                    .apiKey(pineconeKey)
                    .index("xunfei-index")
                    .nameSpace(ns)
                    .build();
        });
    }

    /**
     * 获取 Pinecone index 的 data plane host，用于 REST API 调用
     * <p>
     * 通过 Pinecone controller API (describe_index) 获取 index 的真实 host，
     * 避免硬编码错误的 hostname。结果会被缓存。
     *
     * @return Pinecone index host URL (如 https://xunfei-index-xxxxx.svc.xxx.pinecone.io)
     */
    public String getIndexHost() {
        if (cachedIndexHost != null) {
            return cachedIndexHost;
        }
        synchronized (this) {
            if (cachedIndexHost != null) {
                return cachedIndexHost;
            }
            try {
                RestTemplate rt = new RestTemplate(new SimpleClientHttpRequestFactory());
                HttpHeaders headers = new HttpHeaders();
                headers.set("Api-Key", pineconeKey);
                headers.setContentType(MediaType.APPLICATION_JSON);

                String url = "https://api.pinecone.io/indexes/xunfei-index";
                log.info("获取 Pinecone index 信息: {}", url);

                ResponseEntity<Map> response = rt.exchange(
                        url, HttpMethod.GET,
                        new HttpEntity<>(headers),
                        Map.class);

                if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                    Object host = response.getBody().get("host");
                    if (host != null) {
                        cachedIndexHost = "https://" + host.toString();
                        log.info("Pinecone index host 获取成功: {}", cachedIndexHost);
                    }
                }

                if (cachedIndexHost == null) {
                    log.warn("Pinecone describe_index 未返回 host 字段，使用备用地址");
                    cachedIndexHost = "https://xunfei-index-external.pinecone.io";
                }
            } catch (Exception e) {
                log.error("获取 Pinecone index host 失败，使用备用地址: {}", e.getMessage());
                cachedIndexHost = "https://xunfei-index-external.pinecone.io";
            }
            return cachedIndexHost;
        }
    }

    /**
     * 移除缓存的 EmbeddingStore 实例
     * 用于知识库删除时清理对应 namespace 的连接
     */
    public void evictStore(String namespace) {
        PineconeEmbeddingStore removed = storeCache.remove(namespace);
        if (removed != null) {
            log.info("已清理 PineconeEmbeddingStore 缓存: namespace={}", namespace);
        }
    }
}
