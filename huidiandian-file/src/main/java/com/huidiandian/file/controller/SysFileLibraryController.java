package com.huidiandian.file.controller;

import com.huidiandian.common.core.controller.BaseController;
import com.huidiandian.common.core.domain.AjaxResult;
import com.huidiandian.file.domain.SysFolder;
import com.huidiandian.file.domain.SysFileEntity;
import com.huidiandian.file.service.ISysFolderService;
import com.huidiandian.file.mapper.SysFileMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.huidiandian.common.utils.SecurityUtils;
import com.huidiandian.common.core.domain.model.LoginUser;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.huidiandian.common.annotation.RateLimiter;
import com.huidiandian.common.enums.LimitType;

/**
 * 通用文件库控制器
 */
@RateLimiter(time = 60, count = 60, limitType = LimitType.IP)
@RestController
@RequestMapping("/system/file/library")
public class SysFileLibraryController extends BaseController {
    @Autowired
    private ISysFolderService sysFolderService;

    @Autowired
    private SysFileMapper sysFileMapper;

    @GetMapping("/list")
    public AjaxResult list(Long parentId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        if (parentId == null)
            parentId = 0L;

        LoginUser loginUser = SecurityUtils.getLoginUser();

        // 文件夹不分页
        SysFolder folderQuery = new SysFolder();
        folderQuery.setParentId(parentId);
        // 如果不是超级管理员且不是数据管理员，则只能查看自己的数据
        if (!SecurityUtils.isDataAdmin()) {
            folderQuery.setUserId(loginUser.getUserId());
        }
        List<SysFolder> folders = sysFolderService.selectList(folderQuery);

        // 文件列表分页
        com.github.pagehelper.PageHelper.startPage(pageNum, pageSize);
        SysFileEntity fileQuery = new SysFileEntity();
        fileQuery.setFolderId(parentId);
        // 如果不是超级管理员且不是数据管理员，则只能查看自己的数据
        if (!SecurityUtils.isDataAdmin()) {
            fileQuery.setUserId(loginUser.getUserId());
        }
        List<SysFileEntity> files = sysFileMapper.selectList(fileQuery);
        com.github.pagehelper.PageInfo<SysFileEntity> pageInfo = new com.github.pagehelper.PageInfo<>(files);

        Map<String, Object> data = new HashMap<>();
        data.put("folders", folders);
        data.put("files", pageInfo.getList());
        data.put("total", pageInfo.getTotal());

        return AjaxResult.success(data);
    }

    @GetMapping("/folder/list")
    public AjaxResult folderList() {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        SysFolder folderQuery = new SysFolder();
        if (!SecurityUtils.isDataAdmin()) {
            folderQuery.setUserId(loginUser.getUserId());
        }
        List<SysFolder> folders = sysFolderService.selectList(folderQuery);
        return AjaxResult.success(folders);
    }

    @PostMapping("/folder")
    public AjaxResult add(@RequestBody SysFolder folder) {
        folder.setUserId(SecurityUtils.getUserId());
        folder.setCreateBy(SecurityUtils.getUsername());
        return toAjax(sysFolderService.insertFolder(folder));
    }

    @PutMapping("/folder")
    public AjaxResult edit(@RequestBody SysFolder folder) {
        return toAjax(sysFolderService.updateFolder(folder));
    }

    @DeleteMapping("/folder/{id}")
    public AjaxResult remove(@PathVariable Long id) {
        // 权限校验
        if (!SecurityUtils.isDataAdmin()) {
            SysFolder folder = sysFolderService.selectById(id);
            if (folder != null && !SecurityUtils.getUserId().equals(folder.getUserId())) {
                return AjaxResult.error("权限不足，只能删除自己创建的文件夹");
            }
        }
        try {
            return toAjax(sysFolderService.deleteFolderById(id));
        } catch (Exception e) {
            return AjaxResult.error(e.getMessage());
        }
    }

    @PutMapping("/file/rename")
    public AjaxResult renameFile(@RequestBody SysFileEntity file) {
        if (file.getId() == null)
            return AjaxResult.error("ID不能为空");
        return toAjax(sysFileMapper.update(file));
    }

    @PutMapping("/file/move")
    public AjaxResult moveFile(@RequestBody SysFileEntity file) {
        if (file.getId() == null || file.getFolderId() == null)
            return AjaxResult.error("ID和目标文件夹不能为空");
        return toAjax(sysFileMapper.update(file));
    }

    @DeleteMapping("/file/{id}")
    public AjaxResult removeFile(@PathVariable Long id) {
        // 权限校验
        if (!SecurityUtils.isDataAdmin()) {
            SysFileEntity file = sysFileMapper.selectById(id);
            if (file != null && !SecurityUtils.getUserId().equals(file.getUserId())) {
                return AjaxResult.error("权限不足，只能删除自己上传的文件");
            }
        }
        return toAjax(sysFileMapper.deleteById(id));
    }
}
