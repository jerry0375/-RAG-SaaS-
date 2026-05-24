package com.sky.service;

import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.result.PageResult;
import com.sky.vo.DishVO;

import java.util.List;


public interface DishService {


    /**
     * 新增菜品
     * @param dishDto
     */
    void saveWithFlavor(DishDTO dishDto);

    /**
     * 分页查询菜品列表
     * @param dishPageQueryDTO
     * @return
     */
    PageResult pageQuery(DishPageQueryDTO dishPageQueryDTO);

    /**
     * 删除菜品
     * @param ids
     */
    void deleteBatch(List<Long> ids);

    /**
     * 根据id查询菜品信息
     * @param id
     * @return
     */
    DishVO getByIdWithFlavor(Long id);

    /**
     * 更新菜品信息
     * @param dishDto
     */
    void updateWithFlavor(DishDTO dishDto);

    /**
     * 更新菜品起售状态
     * @param status
     * @param id
     */
    void updateStatus(Integer status, Integer id);

    /**
     * 根据分类id查询菜品
     * @param categoryId
     * @return
     */
    List<Dish> list(Long categoryId);

    /**
     * 条件查询菜品
     */
    List<DishVO> listWithFlavor(Dish dish);
}
