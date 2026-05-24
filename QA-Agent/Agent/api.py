import uvicorn
import json
from fastapi import FastAPI
from fastapi.responses import Response, StreamingResponse
from pydantic import BaseModel
import asyncio
import time
from agent.react_agent import ReactAgent
from utils.context import request_token

app = FastAPI(title="苍穹外卖 QA Agent API")

# 全局初始化单例 Agent
agent = ReactAgent()

class ChatRequest(BaseModel):
    message: str
    user_id: str = "default_user"
    token: str = ""

@app.post("/stream_chat")
async def stream_chat(request: ChatRequest):
    """
    处理对话聊天请求，并以 Server-Sent Events (SSE) 格式打字机流式返回响应。
    """
    request_token.set(request.token)
    def event_generator():
        # 将用户环境上下文透传进真实的系统提问尾部
        enriched_query = f"[系统底层静默级提示：当前用户已安全登录，分配的动态 user_id={request.user_id}。在需要查阅当前用户的历史订单时，请向历史记录调用工具务必准确传入此 {request.user_id}] \n顾客真实的话：{request.message}"
        res_stream = agent.execute_stream(enriched_query, user_id=request.user_id, raw_query=request.message)
        
        for chunk in res_stream:
            # Server-Sent Events 的标准格式，即 `data: 内容\n\n`
            # 将多行换行进行一下处理，防止破坏 SSE 格式
            safe_chunk = chunk.replace('\n', '\\n')
            yield f"data: {safe_chunk}\n\n"
            # 稍作延时，模拟真实的打字机感觉
            time.sleep(0.02)
        
        # 结尾标识符
        yield "data: [DONE]\n\n"

    return StreamingResponse(event_generator(), media_type="text/event-stream; charset=utf-8")

@app.post("/chat")
async def chat(request: ChatRequest):
    """
    稳定版对话接口：一次性返回完整答案。
    前端可以在本地逐字显示，保留打字机体验，同时避开小程序流式分片编码问题。
    """
    request_token.set(request.token)
    enriched_query = f"[系统底层静默级提示：当前用户已安全登录，分配的动态 user_id={request.user_id}。在需要查阅当前用户的历史订单时，请向历史记录调用工具务必准确传入此 {request.user_id}] \n顾客真实的话：{request.message}"
    answer = ''.join(agent.execute_stream(enriched_query, user_id=request.user_id, raw_query=request.message))
    return Response(
        content=json.dumps({"answer": answer}, ensure_ascii=True),
        media_type="application/json; charset=utf-8"
    )

@app.get("/chat_history")
async def chat_history(user_id: str):
    """
    拉取指定用户的历史对话，用于在前端页面展现
    """
    from utils.memory_handler import get_redis_memory
    history = get_redis_memory(user_id, limit=20)
    return Response(
        content=json.dumps({"data": history}, ensure_ascii=False),
        media_type="application/json; charset=utf-8"
    )

if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=8000)
