package com.hjk.init.hems.hemsinterface.mapper.wj.common;

import com.hjk.init.hems.hemsinterface.domain.dto.MianyangSourceStatus;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

public interface MianyangPendingStatusSourceMapper {
    @Select({"<script>SELECT PatientCode AS patientCode, IS_State AS state FROM VocaPatient",
            "WHERE COALESCE(Deleted,0)=0 AND PatientCode IN",
            "<foreach collection='codes' item='code' open='(' separator=',' close=')'>#{code}</foreach></script>"})
    @Options(timeout = 5)
    List<MianyangSourceStatus> query(@Param("codes") List<String> codes);
}
