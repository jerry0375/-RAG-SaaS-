package com.sky.controller.admin;

import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.result.PageResult;
import com.sky.result.Result;
import com.sky.service.SetmealService;
import com.sky.vo.SetmealVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/setmeal")
@Slf4j
@Api(tags = "套餐管理接口")
public class SetmealController {

    @Autowired
    private SetmealService setmealService;

    /**
     * 新增套餐信息
     */
    @PostMapping
    @ApiOperation("新增套餐信息接口")
    @CacheEvict(value = "setmealCache", key = "#setmealDTO.categoryId")
    public Result save(@RequestBody SetmealDTO setmealDTO) {
        log.info("新增套餐信息接口被调用了...");
        setmealService.saveWithDish(setmealDTO);
        return Result.success();
    }

    /**
     * 分页查询套餐信息
     */
    @GetMapping("/page")
    @ApiOperation("分页查询套餐信息接口")
    public Result<PageResult> page(SetmealPageQueryDTO setmealPageQueryDTO) {
        log.info("分页查询套餐信息接口被调用了...");
        PageResult pageResult = setmealService.pageQuery(setmealPageQueryDTO);
        return Result.success(pageResult);
    }

    /**
     * 根据id删除套餐信息
     */
    @DeleteMapping
    @ApiOperation("根据id删除套餐信息接口")
    @CacheEvict(value = "setmealCache", allEntries = true) // 删除套餐信息后，清除所有套餐相关的缓存数据
    public Result delete(@RequestParam List<Long> ids) {
        log.info("根据id删除套餐信息接口被调用了...");
        setmealService.deleteById(ids);
        return Result.success();
    }

    /**
     * 根据id查询套餐信息
     * @param id
     */
    @GetMapping("/{id}")
    @ApiOperation("根据id查询套餐信息接口")
    public Result<SetmealVO> getById(@PathVariable Long id) {
        log.info("根据id查询套餐信息接口被调用了...");
        SetmealVO setmealVO = setmealService.getById(id);
        return Result.success(setmealVO);
    }

    @PutMapping
    @ApiOperation("修改套餐信息接口")
    @CacheEvict(value = "setmealCache", allEntries = true)
    public Result update(@RequestBody SetmealDTO setmealDTO) {
        log.info("修改套餐信息接口被调用了...");
        setmealService.update(setmealDTO);
        return Result.success();
    }

    @PostMapping("/status/{status}")
    @ApiOperation("修改套餐起售状态接口")
    @CacheEvict(value = "setmealCache", allEntries = true)
    public Result updateStatus(@PathVariable Integer status, @RequestParam Long id) {
        log.info("修改套餐起售状态接口被调用了...");
        setmealService.startOrStop(id, status);
        return Result.success();
    }
}
