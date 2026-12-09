package com.hjk.init.hems.hemsinterface.domain.bo;
import lombok.Data;

/**
 * @author ggBall
 * @version 1.0.0
 * @ClassName OrgInfoRequest.java
 * @Description 单位信息
 * @createTime 2024年03月04日 09:35:00
 */

@Data
public class OrgInfoRequest {

    private String orgId;

    private String idOrg;

    private String orgName;

    private String orgShortName;

    private String orgCode;

    private String orgVisitId;
}
