package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.dto.GoodsSalesDTO;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper {
    /**
     * 新增订单
     * @param orders
     */
    void insert(Orders orders);

    /**
     * 分页查询订单列表
     * @param ordersPageQueryDTO
     * @return
     */
    Page<Orders> pageQuery(OrdersPageQueryDTO ordersPageQueryDTO);

    /**
     * 根据id查询订单详情
     * @param id
     * @return
     */
    @Select("select * from orders where id = #{id}")
    Orders getById(Long id);

    /**
     * 更新订单
     * @param updateOrder
     */
    @Update("update orders set status = #{status}, cancel_reason = #{cancelReason}, cancel_time = #{cancelTime}  where id = #{id}")
    void update(Orders updateOrder);

    /**
     * 订单统计接口
     * @return
     */
    @Select("select count(*) from orders where status = #{status}")
    Integer countStatistics(Integer status);

    /**
     * 查询订单列表，条件：订单状态和下单时间小于某个时间
     */
    @Select("select * from orders where status = #{status} and order_time < #{orderTime}")
    List<Orders> getByStatusAndOrderTimeLT(Integer status, LocalDateTime orderTime);

    /**
     * 统计营业额接口
     * @param map
     * @return
     */
    Double sumByMap(Map map);

    /**
     * 统计订单数量接口
     * @param map1
     * @return
     */
    Integer countOrdersStatistics(Map map1);

    List<GoodsSalesDTO> gesSalesTop10(LocalDateTime begin, LocalDateTime end);

    /**
     * 支付成功更新订单状态（免微信支付本地版）
     */
    @Update("update orders set status = #{status}, pay_status = #{payStatus}, checkout_time = #{checkoutTime} where number = #{number}")
    void mockPaySuccess(Orders orders);
}
