package com.huidiandian.thirdparty.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.huidiandian.thirdparty.mapper.ThirdpartySysFileMapper;
import com.huidiandian.common.core.domain.AjaxResult;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/debug/file")
public class DebugFileController {
    @Autowired
    private ThirdpartySysFileMapper mapper;

    @GetMapping("/all")
    public AjaxResult getAll() {
        return AjaxResult.success(mapper.selectAllFiles());
    }
}
