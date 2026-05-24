import json
import time
import os
import sys

# 把当前路径加入 sys.path 保证能找到 agent 和 utils 模块
sys.path.append(os.path.dirname(os.path.abspath(__file__)))

from utils.logger_handler import logger
from agent.react_agent import ReactAgent
from utils.context import request_token
from utils.memory_handler import redis_client

if not redis_client:
    logger.error("Redis client initialization failed. Worker cannot start.")
    sys.exit(1)

# 初始化单例大模型 Agent
agent = ReactAgent()

def start_worker():
    logger.info("MQ Worker 后台消费进程已启动，正持续阻塞监听 'agent_task_queue' 队列...")
    while True:
        try:
            # BLPOP 将在没有任务时挂起线程，实现 0 CPU 消耗监听，超时设为0表示无限等待
            result = redis_client.blpop("agent_task_queue", timeout=0)
            if not result:
                continue

            # result 是一个 tuple: (b'agent_task_queue', b'{"task_id":"...","message":"...","user_id":"...","token":"...","stream":true}')
            queue_name, raw_data = result
            task = json.loads(raw_data)

            task_id = task.get("task_id")
            user_id = task.get("user_id", "default_user")
            message = task.get("message", "")
            token = task.get("token", "")
            is_stream = task.get("stream", True)

            reply_queue = f"agent_reply:{task_id}"

            logger.info(f"Worker 收到新任务 TaskID: {task_id}, UserID: {user_id}")

            # 设置本线程上下文里的 token
            request_token.set(token)

            # 构建真实的查询
            enriched_query = f"[系统底层静默级提示：当前用户已安全登录，分配的动态 user_id={user_id}。在需要查阅当前用户的历史订单时，请向历史记录调用工具务必准确传入此 {user_id}] \n顾客真实的话：{message}"
            
            # 开始流式投递回 Redis
            res_stream = agent.execute_stream(enriched_query, user_id=user_id, raw_query=message)
            
            for chunk in res_stream:
                # 转义多行给前端SSE格式
                safe_chunk = chunk.replace('\n', '\\n')
                # 扔进专属的答复队列
                redis_client.rpush(reply_queue, safe_chunk)
                
            # 告诉 Java 结束了
            redis_client.rpush(reply_queue, "[DONE]")
            
            # 给队列设置个 60 秒的过期时间，防止积压垃圾 key
            redis_client.expire(reply_queue, 60)

            logger.info(f"Worker 处理完毕 TaskID: {task_id}")

        except Exception as e:
            logger.error(f"Worker 发生异常: {str(e)}")
            time.sleep(1)

if __name__ == '__main__':
    start_worker()
