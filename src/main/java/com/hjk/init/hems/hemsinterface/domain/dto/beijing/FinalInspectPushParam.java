package com.hjk.init.hems.hemsinterface.domain.dto.beijing;

import lombok.Builder;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * @author VinEwardZhu
 * @version 1.0
 * @create 2024-08-27 16:48
 */
@Data
public class FinalInspectPushParam {

    /**
     * 体检编号
     */
    List<Integer> idPatients;
}
