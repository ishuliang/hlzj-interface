package com.hjk.init.hems.hemsinterface.mapper.tr;

import com.hjk.init.hems.hemsinterface.domain.tr.VocaPatient;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.List;

public interface MianyangPendingStatusMapper {
    String PENDING = "COALESCE(Deleted,0)=0 AND IS_State IN ('0','1','2','3','4','5','6','7') "
            + "AND PatientCode NOT LIKE 'V%'";

    @Select("SELECT COALESCE(MAX(ID_Patient),0) FROM VocaPatient WHERE " + PENDING)
    @Options(timeout = 5)
    int upperBound();

    @Select("SELECT COUNT(*) FROM VocaPatient WHERE " + PENDING + " AND ID_Patient <= #{upper}")
    @Options(timeout = 5)
    int countPending(@Param("upper") int upper);

    @Select("SELECT ID_Patient AS idPatient, COALESCE(NULLIF(patientThirdCode,''),PatientCode) AS patientCode, "
            + "IS_State AS isState FROM VocaPatient WHERE " + PENDING
            + " AND ID_Patient > #{after} AND ID_Patient <= #{upper} ORDER BY ID_Patient LIMIT 20")
    @Options(timeout = 5)
    List<VocaPatient> page(@Param("after") int after, @Param("upper") int upper);

    // CAS防止查询体软期间覆盖医生已处理的报告；唯一写入字段为IS_State。
    @Update("UPDATE VocaPatient SET IS_State=#{newState} WHERE ID_Patient=#{id} AND " + PENDING
            + " AND IS_State=#{oldState} AND #{newState} IN ('6','7','8','9') AND #{newState}>IS_State "
            + "AND COALESCE(isRunning,0)<>1 AND COALESCE(canPushReport,0)<>1")
    @Options(timeout = 5)
    int advance(@Param("id") int id, @Param("oldState") String oldState, @Param("newState") String newState);
}
