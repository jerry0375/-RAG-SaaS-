package com.sky.controller.admin;

import com.sky.result.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

@RestController("adminShopController")
@RequestMapping("/admin/shop")
@Api(tags = "商户相关接口")
@Slf4j
public class ShopController {

    @Autowired
    private RedisTemplate redisTemplate;

    @PutMapping("/{status}")
    @ApiOperation("修改商户状态")
    public Result setStatus(@PathVariable Integer status) {
        log.info("修改商户状态: {}", status);
        redisTemplate.opsForValue().set("SHOW_STATUS", status);
        return Result.success();
    }

    @GetMapping("/status")
    @ApiOperation("查询商户状态")
    public Result<Integer> getStatus() {
        log.info("查询商户状态");
        Integer status = (Integer) redisTemplate.opsForValue().get("SHOW_STATUS");
        return Result.success(status);

    }
}
