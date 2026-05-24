package com.sky.controller.admin;


import com.sky.dto.CategoryDTO;
import com.sky.dto.CategoryPageQueryDTO;
import com.sky.entity.Category;
import com.sky.result.PageResult;
import com.sky.result.Result;
import com.sky.service.CategoryService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/category")
@Slf4j
@Api(tags = "分类相关接口")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;

    /**
     * 新增分类
     *
     * @param categoryDTO
     * @return
     */
    @PostMapping
    @ApiOperation("新增分类")
    public Result save(@RequestBody CategoryDTO categoryDTO) {
        log.info("新增分类：{}", categoryDTO);
        categoryService.save(categoryDTO);
        return Result.success();
    }

    /**
     * 分页查询分类列表
     */
    @GetMapping("/page")
    @ApiOperation("分页查询分类列表")
    public Result<PageResult> page(CategoryPageQueryDTO categoryPageQueryDTO){
        log.info("分页查询分类列表：{}", categoryPageQueryDTO);
        PageResult pageResult = categoryService.page(categoryPageQueryDTO);
        return Result.success(pageResult);
    }

    /**
     * 根据id删除分类
     */
    @DeleteMapping
    @ApiOperation("根据id删除分类")
    public Result delete(Long id) {
        log.info("根据id删除分类：{}", id);
        categoryService.delete(id);
        return Result.success();
    }

    /**
     * 根据id修改分类
     * @param categoryDTO
     * @return
     */
    @PutMapping
    @ApiOperation("根据id修改分类")
    public Result update(@RequestBody CategoryDTO categoryDTO) {
        log.info("根据id修改分类：{}", categoryDTO);
        categoryService.update(categoryDTO);
        return Result.success();
    }

    /**
     * 启用或禁用分类
     *
     */
    @PostMapping("/status/{status}")
    @ApiOperation("启用或禁用分类")
    public Result startOrStop(Long id, @PathVariable Integer status) {
        log.info("启用或禁用分类：id={}, status={}", id, status);
        categoryService.startOrStop(id, status);
        return Result.success();
    }

    /**
     *  根据条件查询分类列表
     */
    @GetMapping("/list")
    @ApiOperation("根据条件查询分类列表")
    public Result<List<Category>> list(Integer type) {
        log.info("根据条件查询分类列表：{}", type);
        return Result.success(categoryService.list(type));
    }
}
