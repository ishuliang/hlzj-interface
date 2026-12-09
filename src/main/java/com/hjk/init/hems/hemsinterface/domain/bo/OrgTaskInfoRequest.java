package com.hjk.init.hems.hemsinterface.domain.bo;
import java.io.Serializable;
import lombok.Data;

@Data

public class OrgTaskInfoRequest implements Serializable {

    private String taskId;

    private String taskCode;

    private String taskName;

    private String taskYear;

    private String taskStartDate;

    private String taskEndDate;
}
