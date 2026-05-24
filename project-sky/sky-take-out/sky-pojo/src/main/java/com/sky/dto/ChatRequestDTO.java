package com.sky.dto;

import lombok.Data;
import java.io.Serializable;

/**
 * 前端向 Java 服务端发送的智能体对话请求模型
 */
@Data
public class ChatRequestDTO implements Serializable {

    // 提问的内容
    private String message;

}
