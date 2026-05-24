import contextvars

# 用于在全局上下文中保存每个请求的 JWT Token，方便各个下层的 Tool 直接提取
request_token = contextvars.ContextVar('request_token', default="")
