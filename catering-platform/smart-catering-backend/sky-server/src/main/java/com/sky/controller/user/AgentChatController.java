package com.sky.controller.user;

import com.alibaba.fastjson.JSONObject;
import com.sky.context.BaseContext;
import com.sky.dto.ChatRequestDTO;
import com.sky.result.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/user/chat")
@Api(tags = "C端智能体AI对话接口")
@Slf4j
public class AgentChatController {

    private static final MediaType TEXT_PLAIN_UTF8 = new MediaType("text", "plain", StandardCharsets.UTF_8);

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Value("${sky.agent.url:}")
    private String agentUrl;

    @Value("${sky.agent.chat-url:http://localhost:8000/chat}")
    private String agentChatUrl;

    @PostMapping("/ask")
    @ApiOperation("智能体对话普通返回")
    public Result<String> chat(@RequestBody ChatRequestDTO requestDTO, javax.servlet.http.HttpServletRequest request) {
        Long userId = BaseContext.getCurrentId();
        String token = request.getHeader("authentication");

        try {
            log.info("开始向内网 Python Agent 发起普通对话请求, 用户ID: {}, 询问内容: {}", userId, requestDTO.getMessage());

            String responseText = postToAgent(agentChatUrl, requestDTO.getMessage(), userId, token);
            JSONObject responseJson = JSONObject.parseObject(responseText);
            String answer = responseJson.getString("answer");

            if (answer == null || answer.trim().isEmpty()) {
                return Result.error("AI Agent 未返回有效内容");
            }

            return Result.success(answer);
        } catch (Exception e) {
            log.error("AI 普通对话请求失败", e);
            return Result.error("AI 助手暂时不可用");
        }
    }

    private String postToAgent(String urlText, String message, Long userId, String token) throws Exception {
        String taskId = UUID.randomUUID().toString();
        JSONObject taskJson = new JSONObject();
        taskJson.put("task_id", taskId);
        taskJson.put("message", message);
        taskJson.put("user_id", String.valueOf(userId));
        taskJson.put("token", token);
        taskJson.put("stream", false);

        stringRedisTemplate.opsForList().rightPush("agent_task_queue", taskJson.toJSONString());

        String replyQueueKey = "agent_reply:" + taskId;
        StringBuilder sb = new StringBuilder();
        while (true) {
            String data = stringRedisTemplate.opsForList().leftPop(replyQueueKey, 5, TimeUnit.SECONDS);
            if (data != null) {
                if ("[DONE]".equals(data)) {
                    break;
                }
                // worker 里被转义的换行符在非 SSE 场景下还原回来
                sb.append(data.replace("\\n", "\n"));
            }
        }
        
        JSONObject res = new JSONObject();
        res.put("answer", sb.toString());
        return res.toJSONString();
    }

    /**
     * 接收小程序的对话并在鉴权后向大模型内部端口发起代理请求，原封不动地返回 SSE 推流记录
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @ApiOperation("智能体对话流式返回")
    public SseEmitter streamChat(@RequestBody ChatRequestDTO requestDTO, javax.servlet.http.HttpServletRequest request) {
        SseEmitter emitter = new SseEmitter(0L);
        Long userId = BaseContext.getCurrentId(); 
        String token = request.getHeader("authentication"); 

        CompletableFuture.runAsync(() -> {
            try {
                String taskId = UUID.randomUUID().toString();
                log.info("开始向内网 Redis 队列下发流式对话任务, 任务ID: {}, 用户ID: {}, 内容: {}", taskId, userId, requestDTO.getMessage());
                
                JSONObject taskJson = new JSONObject();
                taskJson.put("task_id", taskId);
                taskJson.put("message", requestDTO.getMessage());
                taskJson.put("user_id", String.valueOf(userId)); 
                taskJson.put("token", token);
                taskJson.put("stream", true);

                // 发送给 Python 工作集群
                stringRedisTemplate.opsForList().rightPush("agent_task_queue", taskJson.toJSONString());

                // 阻塞循环等待 Python 投递的流数据
                String replyQueueKey = "agent_reply:" + taskId;
                while (true) {
                    // 最长阻塞 5秒，防止虚耗 CPU。如果没数据继续等
                    String data = stringRedisTemplate.opsForList().leftPop(replyQueueKey, 5, TimeUnit.SECONDS);
                    if (data != null) {
                        if ("[DONE]".equals(data)) {
                            emitter.send("[DONE]", TEXT_PLAIN_UTF8);
                            emitter.complete();
                            break;
                        }
                        // 发送真实的 Chunk 给微信端
                        emitter.send(data, TEXT_PLAIN_UTF8);
                    }
                }
                log.info("单次 AI 对话流式代理任务完成, TaskID: {}", taskId);

            } catch (Exception e) {
                log.warn("流式长连接提前断开或请求失败: {}", e.getMessage());
                emitter.completeWithError(e);
            }
        });

        return emitter;
    }

    @Value("${sky.agent.history-url:http://localhost:8000/chat_history}")
    private String agentHistoryUrl;

    @GetMapping("/history")
    @ApiOperation("获取智能体历史对话")
    public Result<Object> history() {
        Long userId = BaseContext.getCurrentId();
        try {
            log.info("开始获取历史对话, 用户ID: {}", userId);
            URL url = new URL(agentHistoryUrl + "?user_id=" + userId);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/json");
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(10000);

            if (conn.getResponseCode() != 200) {
                return Result.success(new java.util.ArrayList<>());
            }

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder builder = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    builder.append(line);
                }
                
                JSONObject json = JSONObject.parseObject(builder.toString());
                com.alibaba.fastjson.JSONArray jsonArray = json.getJSONArray("data");
                if (jsonArray != null) {
                    // 转换成标准的 Java List，防止底层 Jackson 序列化 Fastjson 专属类时出错
                    java.util.List<java.util.Map> list = jsonArray.toJavaList(java.util.Map.class);
                    return Result.success(list);
                }
                return Result.success(new java.util.ArrayList<>());
            } finally {
                conn.disconnect();
            }
        } catch (Exception e) {
            log.error("获取历史记录失败", e);
            return Result.success(new java.util.ArrayList<>()); // 出错时也优雅返回空数组给前端
        }
    }
}
