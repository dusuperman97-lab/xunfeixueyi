package com.project.platform.agents.tools;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BilibiliVideoToolTest {

    @Test
    void parseVideosFromJsonReturnsMultipleCleanedVideoResults() throws Exception {
        BilibiliVideoTool tool = new BilibiliVideoTool();

        List<BilibiliVideoTool.VideoResult> videos = tool.parseVideosFromJson("""
                {
                  "code": 0,
                  "data": {
                    "result": [
                      {
                        "result_type": "video",
                        "data": [
                          {
                            "bvid": "BV1abc111111",
                            "title": "<em class=\\\"keyword\\\">机器学习</em> &quot;入门&quot; 教程",
                            "duration": "12:34",
                            "author": "AI老师",
                            "description": "适合零基础学习机器学习。"
                          },
                          {
                            "bvid": "BV1abc222222",
                            "title": "机器学习基础完整课程",
                            "duration": "01:20:00",
                            "author": "算法课堂",
                            "description": "系统讲解模型、训练和评估。"
                          },
                          {
                            "bvid": "BV1abc333333",
                            "title": "机器学习项目实战",
                            "duration": "45:10",
                            "author": "项目实战营",
                            "description": "通过项目理解机器学习流程。"
                          }
                        ]
                      }
                    ]
                  }
                }
                """, 3);

        assertEquals(3, videos.size());
        assertEquals("机器学习 \"入门\" 教程", videos.get(0).getTitle());
        assertEquals("https://www.bilibili.com/video/BV1abc111111", videos.get(0).getUrl());
        assertEquals("12:34", videos.get(0).getDuration());
        assertEquals("AI老师", videos.get(0).getAuthor());
        assertEquals("B站", videos.get(0).getSource());
    }

    @Test
    void parseVideosFromJsonDeduplicatesAndHonorsLimit() throws Exception {
        BilibiliVideoTool tool = new BilibiliVideoTool();

        List<BilibiliVideoTool.VideoResult> videos = tool.parseVideosFromJson("""
                {
                  "code": 0,
                  "data": {
                    "result": [
                      {
                        "result_type": "video",
                        "data": [
                          { "bvid": "BV1same11111", "title": "第一个视频", "duration": "01:00" },
                          { "bvid": "BV1same11111", "title": "重复视频", "duration": "02:00" },
                          { "bvid": "BV1next22222", "title": "第二个视频", "duration": "03:00" },
                          { "bvid": "BV1more33333", "title": "第三个视频", "duration": "04:00" }
                        ]
                      }
                    ]
                  }
                }
                """, 2);

        assertEquals(2, videos.size());
        assertEquals("https://www.bilibili.com/video/BV1same11111", videos.get(0).getUrl());
        assertEquals("https://www.bilibili.com/video/BV1next22222", videos.get(1).getUrl());
    }

    @Test
    void parseVideosFromJsonReturnsEmptyForBusinessError() throws Exception {
        BilibiliVideoTool tool = new BilibiliVideoTool();

        List<BilibiliVideoTool.VideoResult> videos = tool.parseVideosFromJson("""
                {
                  "code": -412,
                  "message": "请求被拦截",
                  "data": null
                }
                """, 3);

        assertTrue(videos.isEmpty());
    }
}
