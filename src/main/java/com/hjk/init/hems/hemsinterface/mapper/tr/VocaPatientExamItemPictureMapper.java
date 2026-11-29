package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatientExamItemPicture;
import tk.mybatis.mapper.additional.insert.InsertListMapper;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

/**
 * @version V1.0
 * @Title:
 * @package com.hjk.init.hems.mapper
 * @author: lan
 * @date: 2020/06/28$ 2:51 PM$
 */
public interface VocaPatientExamItemPictureMapper extends Mapper<VocaPatientExamItemPicture>, InsertListMapper<VocaPatientExamItemPicture>{


    /**
     * 根据patientCode查询
     * @param patientCode
     * @return
     */
    List<VocaPatientExamItemPicture> selectByPatientCode(String patientCode);

    /**
     * 批量插入
     * @param pictureList
     * @return
     */
    int batchInsert(List<VocaPatientExamItemPicture> pictureList);
}
