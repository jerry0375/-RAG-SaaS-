package com.sky.controller.user;

import com.sky.context.BaseContext;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.result.PageResult;
import com.sky.result.Result;
import com.sky.service.OrderService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user/agent")
@Api(tags = "AI智能体内部代理接口")
@Slf4j
public class AgentProxyController {

    @Autowired
    private OrderService orderService;

    @GetMapping("/historyOrders")
    @ApiOperation("供 Python 请求的特定用户历史订单")
    public Result<PageResult> historyOrders(@RequestParam Long userId,
                                            @RequestParam(defaultValue = "1") Integer page,
                                            @RequestParam(defaultValue = "10") Integer pageSize) {
        log.info("接收到内部 AI 代理的历史订单查询请求，用户ID：{}", userId);
        
        OrdersPageQueryDTO queryDTO = new OrdersPageQueryDTO();
        queryDTO.setPage(page);
        queryDTO.setPageSize(pageSize);
        
        // 伪装 Context 用户信息，复用原有的 Service 逻辑
        BaseContext.setCurrentId(userId);
        
        try {
            PageResult pageResult = orderService.historyOrders(queryDTO);
            return Result.success(pageResult);
        } finally {
            // 用完务必清理线程变量以免污染 Tomcat 其他的请求线程
            BaseContext.removeCurrentId();
        }
    }
}
