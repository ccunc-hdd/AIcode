package com.huidiandian.flow.adapter;

import com.huidiandian.flow.vo.WarmFlowInteractiveTypeVo;

public interface WarmFlowAdapter {
    boolean isAdapter(Integer warmFlowType);

    boolean adapter(WarmFlowInteractiveTypeVo obj);
}
