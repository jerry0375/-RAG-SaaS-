package com.sky.controller.user;

import com.sky.dto.DishPageQueryDTO;
import com.sky.dto.OrdersDTO;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.dto.OrdersSubmitDTO;
import com.sky.entity.Orders;
import com.sky.result.PageResult;
import com.sky.result.Result;
import com.sky.service.OrderService;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user/order")
@Api(tags = "C端订单接口")
@Slf4j
public class OrderController {
    @Autowired
    private OrderService orderService;

     /**
      * 用户下单接口
      *
      * @return
      */
     @PostMapping("/submit")
     @ApiOperation("用户下单接口")
     public Result<OrderSubmitVO> submit(@RequestBody OrdersSubmitDTO ordersDTO) {
         log.info("用户下单接口被调用了...");
         OrderSubmitVO orderVO = orderService.submitOrder(ordersDTO);
         return Result.success(orderVO);
     }

    /**
     * 历史订单接口
     */
    @GetMapping("/historyOrders")
    @ApiOperation("历史订单接口分页查询接口")
    public Result<PageResult> historyOrders(OrdersPageQueryDTO ordersPageQueryDTO) {
        log.info("历史订单接口被调用了...");
        PageResult pageResult = orderService.historyOrders(ordersPageQueryDTO);
        return Result.success(pageResult);
    }

    /**
     * 查询订单详情接口
     */
    @GetMapping("/orderDetail/{id}")
    @ApiOperation("查询订单详情接口")
    public Result<OrderVO> getById(@PathVariable Long id) {
        log.info("查询订单详情接口被调用了...");
        OrderVO orderVO = orderService.details(id);
        return Result.success(orderVO);
    }

    /**
     * 取消订单接口
     *
     */
    @PutMapping("/cancel/{id}")
    @ApiOperation("取消订单接口")
    public Result userCancelById(@PathVariable Long id) {
        log.info("取消订单接口被调用了...");
        orderService.userCancelById(id);
        return Result.success();
    }

    /**
     * 再来一单接口
     */
    @PostMapping("/repetition/{id}")
    @ApiOperation("再来一单接口")
    public Result repetition(@PathVariable Long id) {
        log.info("再来一单接口被调用了...");
        orderService.repetition(id);
        return Result.success();
    }

    /**
     * 订单催单接口
     */
    @GetMapping("/reminder/{orderId}")
    @ApiOperation("订单催单接口")
    public Result reminder(@PathVariable Long orderId) {
        orderService.reminder(orderId);
        return Result.success();
    }

    /**
     * 模拟订单支付
     */
    @PutMapping("/payment")
    @ApiOperation("模拟订单支付")
    public Result payment(@RequestBody com.alibaba.fastjson.JSONObject jsonObject) {
        log.info("模拟订单支付：{}", jsonObject);
        String orderNumber = jsonObject.getString("orderNumber");
        // 调用业务方法完成订单状态流转（跳过微信API）
        orderService.paySuccess(orderNumber);
        // 返回成功，骗过前端
        return Result.success();
    }
}
