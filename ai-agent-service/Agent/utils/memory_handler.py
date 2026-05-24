import json
import redis
from utils.logger_handler import logger

# 假设 Redis 运行在本地默认端口 6379，无密码设置（与苍穹外卖 Java 端保持一致）
try:
    redis_client = redis.Redis(host='localhost', port=6379, db=0, decode_responses=True)
except Exception as e:
    logger.error(f"Redis 连接初始化失败: {str(e)}")
    redis_client = None

def get_redis_memory(user_id: str, limit: int = 6):
    """
    获取指定用户的最近几次聊天记录
    limit=6 意味着最多拉取最近的 3 轮对话 (3 user + 3 ai)
    """
    if not redis_client:
        return []
    
    key = f"chat_memory:{user_id}"
    try:
        raw_msgs = redis_client.lrange(key, -limit, -1)
        return [json.loads(m) for m in raw_msgs]
    except Exception as e:
        logger.error(f"获取 Redis 记忆失败: {str(e)}")
        return []

def append_to_redis_memory(user_id: str, role: str, content: str):
    """
    追加聊天记录到 Redis，并设置过期时间为 1 周
    """
    if not redis_client:
        return

    key = f"chat_memory:{user_id}"
    msg = json.dumps({"role": role, "content": content}, ensure_ascii=False)
    try:
        redis_client.rpush(key, msg)
        # 一周的秒数 = 7 * 24 * 60 * 60 = 604800
        redis_client.expire(key, 604800)
    except Exception as e:
        logger.error(f"追加 Redis 记忆失败: {str(e)}")
