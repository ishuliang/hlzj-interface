package com.hjk.init.hems.hemsinterface.service.tiaoding;

import com.hjk.init.hems.hemsinterface.domain.bo.ApiResponse;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * @author zlp
 * @description
 * @since 2025/5/19
 */
public interface TestService {
    ApiResponse reportData(String patientCode);

    void exportPatientJson(HttpServletResponse response, List<String> patientCodes);

    ApiResponse exportExaminationFormJson(List<String> patientCodes);

    void importPatientJson(MultipartFile file);
}
