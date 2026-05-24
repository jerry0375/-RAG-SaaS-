package com.sky.task;

import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
public class OrderTask {

    @Autowired
    private OrderMapper orderMapper;

    /**
     * 处理超时订单的定时任务
     * 每分钟执行一次
     */
    @Scheduled(cron = "0 * * * * ?")
    public void processTimeoutOrders() {
        log.info("处理超时订单的定时任务被调用了...");
        LocalDateTime time = LocalDateTime.now().plusMinutes(-15);
        // 十五分钟超时
        List<Orders> list = orderMapper.getByStatusAndOrderTimeLT(Orders.PENDING_PAYMENT, time);

        if (list != null && !list.isEmpty()) {
            for (Orders orders : list) {
                log.info("处理超时订单，订单id：{}", orders.getId());
                Orders updateOrder = Orders.builder()
                        .status(Orders.CANCELLED)
                        .cancelReason("订单超时，自动取消")
                        .cancelTime(LocalDateTime.now())
                        .build();
                updateOrder.setId(orders.getId());
                orderMapper.update(updateOrder);
            }
        }
    }

    /**
     * 派送中订单自动完成的定时任务
     * 每天凌晨1点执行一次
     */
    @Scheduled(cron = "0 0 1 * * ?")
    public void processDeliveryOrders() {
        log.info("派送中订单自动完成的定时任务被调用了...");
        List<Orders> list = orderMapper.getByStatusAndOrderTimeLT(Orders.DELIVERY_IN_PROGRESS, LocalDateTime.now().plusMinutes(-60));
        if (list != null && !list.isEmpty()) {
            for (Orders orders : list) {
                log.info("处理派送订单，订单id：{}", orders.getId());
                Orders updateOrder = Orders.builder()
                        .status(Orders.COMPLETED)
                        .build();
                updateOrder.setId(orders.getId());
                orderMapper.update(updateOrder);
            }
        }
    }
}

