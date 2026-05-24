package com.sky.service;

import com.sky.dto.ShoppingCartDTO;
import com.sky.entity.ShoppingCart;

import java.util.List;

public interface ShoppingCartService {
        /**
        * 添加购物车接口
        *
        * @return
        */
        void addShoppingCart(ShoppingCartDTO shoppingCartDTO);

        /**
         * 查看购物车接口
         */
        List<ShoppingCart> showShoppingCart();

        /**
         * 清空购物车接口
         */
        void cleanShoppingCart();

        /**
         * 减少购物车接口
         * @param shoppingCartDTO
         */
        void subShoppingCart(ShoppingCartDTO shoppingCartDTO);
}
