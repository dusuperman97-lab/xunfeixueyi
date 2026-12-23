package com.project.platform.vo;

import lombok.Data;

@Data
public class FileInfoVO {
    private String url;
    private String name;
    /** 相对路径（如 /file/xxx.jpg），供头像等需要与环境解耦的场景使用 */
    private String path;
}
