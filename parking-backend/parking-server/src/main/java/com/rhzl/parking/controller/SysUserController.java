package com.rhzl.parking.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rhzl.parking.common.result.R;
import com.rhzl.parking.entity.SysUser;
import com.rhzl.parking.service.SysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 账号管理：管理「当前租户」下的运营账号。
 * <p>
 * 租户管理员只能看到并操作自己租户的账号；平台运营切到某个租户后同样只操作该租户的账号。
 */
@Tag(name = "11-账号管理")
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class SysUserController {

    private final SysUserService userService;

    @Operation(summary = "账号分页（当前租户）")
    @GetMapping("/page")
    public R<Page<SysUser>> page(@RequestParam(defaultValue = "1") int pageNum,
                                 @RequestParam(defaultValue = "10") int pageSize,
                                 @RequestParam(required = false) String keyword) {
        return R.ok(userService.page(pageNum, pageSize, keyword));
    }

    @Operation(summary = "新建账号（当前租户）")
    @PostMapping
    public R<SysUser> create(@RequestBody SysUser user) {
        SysUser created = userService.create(user);
        created.setPassword(null);
        return R.ok(created);
    }

    @Operation(summary = "修改账号（姓名/角色/启停）")
    @PutMapping
    public R<SysUser> update(@RequestBody SysUser user) {
        SysUser updated = userService.update(user);
        updated.setPassword(null);
        return R.ok(updated);
    }

    @Operation(summary = "重置密码")
    @PostMapping("/{id}/password")
    public R<Void> resetPassword(@PathVariable Long id, @RequestParam String password) {
        userService.resetPassword(id, password);
        return R.ok();
    }

    @Operation(summary = "删除账号")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return R.ok();
    }
}
