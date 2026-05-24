from agent.tools.agent_tools import *
from utils.prmopt_loader import load_system_prompts
from model.factory import chat_model
from langchain.agents import create_agent
from agent.tools.middleware import *
from utils.memory_handler import get_redis_memory, append_to_redis_memory

class ReactAgent:
    def __init__(self):
        self.agent = create_agent(
            model = chat_model,
            system_prompt = load_system_prompts(),
            tools = [rag_summarize, get_weather, get_user_location, get_user_id, get_current_month, fetch_external_data, fill_context_for_report, query_takeout_dishes, query_shop_status, query_order_history, add_to_cart],
            middleware=[monitor_tool, log_before_model, report_prompt_switch]
        )

    def execute_stream(self, query, user_id=None, raw_query=None):
        messages = []
        
        # 如果传入了 user_id，则加载历史记录
        if user_id:
            try:
                history = get_redis_memory(user_id, limit=6)
                messages.extend(history)
            except Exception as e:
                pass
                
        messages.append({"role": "user", "content": query})

        input_dict = {
            "messages": messages
        }
        last_ai_text = ""

        for chunk in self.agent.stream(input_dict, stream_mode="values", context={"report": False}):
            lm = chunk["messages"][-1]
            
            # 兼容对象和字典两种可能
            msg_type = getattr(lm, "type", "")
            content = getattr(lm, "content", "")
            if isinstance(lm, dict):
                msg_type = lm.get("type", "")
                content = lm.get("content", "")
                
            # 过滤掉非AI生成的内容
            if msg_type == "ai" and content:
                text = content

                if text.startswith(last_ai_text):
                    delta = text[len(last_ai_text):]
                elif text == last_ai_text:
                    delta = ""
                else:
                    delta = text

                last_ai_text = text

                for char in delta:
                    yield char

        # 整个流处理结束后，把问答记录追加进 Redis
        if user_id and raw_query and last_ai_text:
            try:
                append_to_redis_memory(user_id, "user", raw_query)
                append_to_redis_memory(user_id, "ai", last_ai_text)
            except Exception as e:
                pass

if __name__ == '__main__':
    agent = ReactAgent()
    query = "给我生成个人使用报告。"
    for res in agent.execute_stream(query):
        print(res, end=' ', flush=True)
