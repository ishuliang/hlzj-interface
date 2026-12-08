package com.hjk.init.hems.hemsinterface.service.tianfangda;

import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import com.hjk.init.hems.hemsinterface.domain.vo.DangerValueRequestVO;
import com.hjk.init.hems.hemsinterface.domain.vo.DangerValueResponseVO;

/**
 * @author zlp
 * @description
 * @since 2025/5/16
 */
public interface DangerValueService {
    ApiResponse getDangerValueByPatientId(DangerValueRequestVO requestVO);
}
