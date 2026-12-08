package com.hjk.init.hems.hemsinterface.service.weining;

import com.alibaba.fastjson.JSONObject;
import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.vo.DangerValueRequestVO;

/**
 * @author zlp
 * @description
 * @since 2025/5/16
 */
public interface DangerValueService {
    ApiResponse getDangerValueByPatientId(DangerValueRequestVO requestVO);

    /**
     * 同步/修改危急值（转发至三方）
     */
    ApiResponse dangerValueSync(JSONObject dto);

    /**
     * 撤销危急值（转发至三方）
     */
    ApiResponse dangerValueCancel(JSONObject dto);

    /**
     * 查询危急值（转发至三方）
     */
    ApiResponse dangerValueQuery(JSONObject dto);
}
