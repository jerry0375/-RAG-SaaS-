package com.sky.service;


import com.sky.dto.OrdersDTO;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.dto.OrdersRejectionDTO;
import com.sky.dto.OrdersSubmitDTO;
import com.sky.result.PageResult;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;

public interface OrderService {
    /**
     * 用户下单接口
     * @param ordersDTO
     * @return
     */
    OrderSubmitVO submitOrder(OrdersSubmitDTO ordersDTO);

    /**
     * 历史订单接口分页查询接口
     * @param ordersPageQueryDTO
     * @return
     */
    PageResult historyOrders(OrdersPageQueryDTO ordersPageQueryDTO);

    /**
     * 查询订单详情接口
     * @param id
     * @return
     */
    OrderVO details(Long id);

    /**
     *  用户取消订单接口
     * @param id
     */
    void userCancelById(Long id);

    /**
     * 再来一单接口
     * @param id
     */
    void repetition(Long id);

    /**
     * 订单搜索接口
     * @param ordersPageQueryDTO
     * @return
     */
    PageResult conditionSearch(OrdersPageQueryDTO ordersPageQueryDTO);

    /**
     * 订单统计接口
     * @return
     */
    OrderStatisticsVO statistics();

    /**
     * 接单接口
     * @param id
     */
    void confirm(Long id);

    /**
     * 拒单接口
     * @param ordersRejectionDTO
     */
    void reject(OrdersRejectionDTO ordersRejectionDTO) throws Exception;

    /**
     * 发货接口
     * @param id
     */
    void delivery(Long id);

    /**
     * 取消订单接口
     * @param ordersRejectionDTO
     */
    void cancel(OrdersRejectionDTO ordersRejectionDTO);

    /**
     * 完成订单接口
     * @param id
     */
    void complete(Long id) throws Exception;

    /**
     * 订单催单接口
     * @param orderId
     */
    void reminder(Long orderId);

    /**
     * 模拟支付成功
     * @param outTradeNo 订单号
     */
    void paySuccess(String outTradeNo);
}
