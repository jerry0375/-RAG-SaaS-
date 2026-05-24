import os
import requests

from langchain_core.tools import tool
from rag.rag_service import RagSummarizeService
import random
from utils.config_handler import agent_conf
from utils.logger_handler import logger
from utils.path_tool import get_abs_path

rag = RagSummarizeService()
user_ids = ["1001", "1002", "1003", "1004", "1005", "1006", "1007", "1008", "1009", "1010"]
external_data = {}

@tool(description="基于RAG的文本摘要工具，输入一个查询，返回相关的摘要信息")
def rag_summarize(query):
    return rag.rag_summarize(query)

@tool(description="获取当前天气信息的工具，输入一个地点，返回该地点的天气信息")
def get_weather(city):
    weather = "晴天"
    return f"城市{city}天气为{weather}"

@tool(description="获取当前位置信息的工具，返回地点的位置信息")
def get_user_location():
    return random.choice(["北京", "上海", "广州", "深圳"])

@tool(description="获取当前用户ID的工具，返回该用户的相关信息")
def get_user_id():
    return random.choice(user_ids)

@tool(description="获取当前月份的工具，返回月份的信息")
def get_current_month():
    return random.choice(["2025-01", "2025-02", "2025-03", "2025-04", "2025-05", "2025-06", "2025-07", "2025-08", "2025-09", "2025-10", "2025-11", "2025-12"])



def generate_external_data():
    if not external_data:
        path = get_abs_path(agent_conf["external_data_path"])
        if not os.path.exists(path):
            raise FileExistsError("External data file not found: {}".format(path))
        with open(path, 'r', encoding="utf-8") as f:
            for line in f.readlines()[1:]:
                line = line.strip()
                arr = line.split(",")
                userid = arr[0].replace('"', '')
                feature = arr[1].replace('"', '')
                efficency = arr[2].replace('"', '')
                consumable = arr[3].replace('"', '')
                comparison = arr[4].replace('"', '')
                time = arr[5].replace('"', '')

                if userid not in external_data:
                    external_data[userid] = {}

                external_data[userid][time] = {
                    "特征": feature,
                    "效率": efficency,
                    "消耗": consumable,
                    "对比": comparison
                }

@tool(description="获取外部数据的工具，输入用户ID和月份，返回该用户在该月份的相关数据")
def fetch_external_data(userid, month):
    generate_external_data()

    try:
        return external_data[userid][month]
    except KeyError:
        logger.error("No external data found for user {} in month {}".format(userid, month))

@tool(description="报告提示词切换工具，输入一个提示词名称，切换到对应的提示词")
def fill_context_for_report():
    return "fill_context_for_report已调用"

@tool(description="查询外卖库中起售菜品的工具，可以输入分类名称（如'热菜','凉菜'，可以传空字符串查询所有），返回菜品的名称、价格、描述等信息。适合应对用户推荐菜品的要求。")
def query_takeout_dishes(category_name: str = ""):
    """真实的去向 Java 后端发送网络请求获取当前正在起售的外卖菜品"""
    try:
        # 假设 Java 端运行在本机的 8080 端口，这里调用我们外卖项目里的菜品查询前台接口
        url = "http://localhost:8080/user/dish/list"
        
        # 不传 categoryId 默认获取所有起售菜品
        response = requests.get(url)
        if response.status_code == 200:
            result = response.json()
            # 简化返回给大模型的文本，大模型只能看懂文字
            dishes = result.get("data", [])
            if not dishes:
                return "当前没有任何起售的菜品。"
            
            dish_info = []
            for d in dishes:
                dish_info.append(f"[编号: {d.get('id')}] 菜名: {d.get('name')}, 价格: {d.get('price')}元, 描述: {d.get('description', '无')}")
            
            return "\\n".join(dish_info)
        else:
            return f"查询菜品失败，HTTP状态码：{response.status_code}"
    except Exception as e:
        return f"查询菜品时发生网络错误：{str(e)}"

@tool(description="自动将菜品加入购物车的工具。必须在用户明确确认加购某道菜品后调用。你需要传入此菜品的底层编号 dish_id。")
def add_to_cart(dish_id: int):
    """带着前端发来的用户 JWT 令牌，像微信小程序一样发送原生加购请求"""
    try:
        from utils.context import request_token
        token = request_token.get()
        if not token:
            return "加入购物车失败：当前会话中未提供用户合法登录令牌 JWT。"
            
        url = "http://localhost:8080/user/shoppingCart/add"
        headers = {
            "Content-Type": "application/json",
            "authentication": token
        }
        # 传递 dishId
        data = {
            "dishId": dish_id
        }
        res = requests.post(url, json=data, headers=headers)
        if res.status_code == 200:
            result = res.json()
            if result.get("code") == 1:
                return "已成功加入购物车"
            else:
                return f"加购被系统拒绝: {result.get('msg')}"
        return f"加入购物车失败，服务器返回 {res.status_code}"
    except Exception as e:
        return f"加入购物车时发生异常: {str(e)}"

@tool(description="查询由于店主设置导致的外卖店铺营业状态的工具，返回店铺当前是否由于店主手动控制而在营业或休息状态。如果打烊则必须明确告知用户暂时无法点餐。")
def query_shop_status():
    """真实的去向 Java 后端发送网络请求获取营业状态"""
    try:
        url = "http://localhost:8080/user/shop/status"
        response = requests.get(url)
        if response.status_code == 200:
            result = response.json()
            status = result.get("data", 0)
            return "当前店铺处于营业中状态，允许点餐下单。" if status == 1 else "当前店铺已经打烊休息，明确告诉用户暂停接单。"
        return "无法查询到营业状态"
    except Exception as e:
        return f"查询状态发生网络错误：{str(e)}"


@tool(description="查询用户近期点单历史记录的工具。必须传入系统上下文中给出的明确 user_id。返回用户近期前五条历史外卖订单，用于分析顾客口味和常点菜品来做出精准老顾客个性化推荐。当你决定推荐菜品时，你需要同时组合调用这个历史查询工具。")
def query_order_history(user_id: str):
    """访问内部专属代理接口获取特定用户的订单历史"""
    try:
        url = f"http://localhost:8080/user/agent/historyOrders?userId={user_id}&page=1&pageSize=5"
        response = requests.get(url)
        if response.status_code == 200:
            result = response.json()
            records = result.get("data", {}).get("records", [])
            if not records:
                return "该用户是一为新客，暂无任何历史点餐记录。"
            
            history_info = []
            for record in records:
                order_time = str(record.get("orderTime", "未知时间")).replace("T", " ")
                
                # Java 后端的 historyOrders 返回的是 orderDetailList 数组，而不是 orderDishes 字符串
                details = record.get("orderDetailList", [])
                if details:
                    dishes_arr = []
                    for d in details:
                        name = d.get("name", "未知菜品")
                        num = d.get("number", 1)
                        dishes_arr.append(f"{name}*{num}")
                    dishes_str = "，".join(dishes_arr)
                else:
                    dishes_str = record.get("orderDishes", "无菜品信息")
                    
                history_info.append(f"下单时间: {order_time}, 详情: {dishes_str}")
            
            return "该用户过去最近的五单点餐历史如下：\n" + "\n".join(history_info)
        return f"历史订单查询失败，HTTP状态码：{response.status_code}"
    except Exception as e:
        return f"历史订单查询发生网络故障：{str(e)}"

if __name__ == '__main__':
    print(fetch_external_data("1001", "2025-01"))

