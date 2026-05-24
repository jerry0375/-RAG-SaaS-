package com.sky.controller.admin;

import com.sky.dto.OrdersConfirmDTO;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.dto.OrdersRejectionDTO;
import com.sky.result.PageResult;
import com.sky.result.Result;
import com.sky.service.OrderService;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController("adminOrderController")
@RequestMapping("/admin/order")
@Api("订单管理接口")
@Slf4j
public class OrderController {
    @Autowired
    private OrderService orderService;

    /**
     * 订单搜索
     */
    @GetMapping("/conditionSearch")
    @ApiOperation("订单搜索接口")
    public Result<PageResult> conditionSearch(OrdersPageQueryDTO ordersPageQueryDTO) {
        log.info("订单搜索接口被调用了...");
        PageResult pageResult = orderService.conditionSearch(ordersPageQueryDTO);
        return Result.success(pageResult);
    }

    /**
     * 订单统计接口
     */
    @GetMapping("/statistics")
    @ApiOperation("订单统计接口")
    public Result<OrderStatisticsVO> statistics() {
        log.info("订单统计接口被调用了...");
        OrderStatisticsVO orderStatisticsVO = orderService.statistics();
        return Result.success(orderStatisticsVO);
    }

    /**
     * 查询订单详情接口
     */
    @GetMapping("/details/{id}")
    @ApiOperation("查询订单详情接口")
    public Result<OrderVO> details(@PathVariable Long id) {
        log.info("查询订单详情接口被调用了...");
        OrderVO orderVO = orderService.details(id);
        return Result.success(orderVO);
    }

    /**
     * 接单接口
     */
    @PutMapping("/confirm")
    @ApiOperation("接单接口")
    public Result confirm(@RequestBody OrdersConfirmDTO ordersConfirmDTO){
        log.info("接单接口被调用了...");
        orderService.confirm(ordersConfirmDTO.getId());
        return Result.success();
    }

    /**
     * 拒单接口
     */
    @PutMapping("/rejection")
    @ApiOperation("拒单接口")
    public Result reject(@RequestBody OrdersRejectionDTO ordersRejectionDTO) throws Exception {
        log.info("拒单接口被调用了...");
        orderService.reject(ordersRejectionDTO);
        return Result.success();
    }

    /**
     * 取消订单接口
     */
    @PutMapping("/cancel")
    @ApiOperation("取消订单接口")
    public Result cancel(@RequestBody OrdersRejectionDTO ordersRejectionDTO) throws Exception {
        log.info("取消订单接口被调用了...");
        orderService.cancel(ordersRejectionDTO);
        return Result.success();
    }

    /**
     * 派送订单接口
     */
    @PutMapping("/delivery/{id}")
    @ApiOperation("派送订单接口")
    public Result delivery(@PathVariable Long id) {
        log.info("派送订单接口被调用了...");
        orderService.delivery(id);
        return Result.success();
    }

    /**
     * 完成订单接口
     */
    @PutMapping("/complete/{id}")
    @ApiOperation("完成订单接口")
    public Result complete(@PathVariable Long id) throws Exception {
        log.info("完成订单接口被调用了...");
        orderService.complete(id);
        return Result.success();
    }
}
