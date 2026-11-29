package com.hjk.init.hems.hemsinterface.domain.bo.donghua;

/**
 * @author zlp
 * @description 三方体软常量（东华 PUB0132 WebService / RequestSubmit）
 * @since 2026/3/6
 */
public interface ThirdConstant {

    // =================================================================
    // 东华体软 PUB0132 WebService（RequestSubmitNew）常量 —— 新接口，文档《东华体软主检接口文档》+ 现场示例
    // =================================================================

    /**
     * PUB0132 WebService 服务路径（Cache/Ensemble 类路径）
     */
    String WS_SERVICE_PATH = "/csp/hsb/DHC.Published.PUB0132.BS.PUB0132.cls";

    /**
     * SOAP Action：方法为 RequestSubmitNew（现场示例确认；报文元素 RequestCode/RequestParam）
     */
    String WS_SOAP_ACTION = "http://www.dhcc.com.cn/DHC.Published.PUB0132.BS.PUB0132.RequestSubmitNew";

    /**
     * XML 命名空间
     */
    String WS_NAMESPACE = "http://www.dhcc.com.cn";

    // ---------------- RequestCode（业务码），定义见《东华体软主检接口文档》----------------
    /** 查询分科结果 */
    String RP_QUERY_FENKE_RESULT = "RP001";
    /** 查询站点列表（体检科室） */
    String RP_QUERY_STATION_LIST = "RP002";
    /** 查询结论建议级别 */
    String RP_QUERY_CONCLUSION_LEVEL = "RP003";
    /** 查询结论建议库 */
    String RP_QUERY_CONCLUSION_LIB = "RP004";
    /** 回传总检结果 */
    String RP_PUSH_REPORT = "RP005";
    /** 状态变更 */
    String RP_STATUS_CHANGE = "RP006";
    /** 根据总检日期或登记号查询全部总检记录 */
    String RP_QUERY_REPORT_RECORDS = "RP007";

    // =================================================================
    // 以下为旧 REST 接口路径常量（./api/public/open/json/*）。
    // =================================================================

    // 体检接口调用路径 - 用户字典查询
    String API_QUERY_USERS = "";
    // 体检接口调用路径 - 结论字典查询
    String API_DICT_CONCLUSION = "";
    // 体检接口调用路径 - 危急值查询
    String API_DANGER_VALUE = "";
    // 体检接口调用路径 - 查询体检号
    String API_PATIENT_EXAM_BY_ID = "";
    // 体检接口调用路径 - 体检状态查询
    String API_PATIENT_STATUS = "";
    // 体检接口调用路径 - 体检人数据查询
    String API_PATIENT_EXAM_RESULT_QUERY = "";
    // 体检接口调用路径 - 推送主检结论
    String API_SYNC_GENERAL_CONCLUSIONS = "";
    // 体检接口调用路径 - 主检结论查询
    String API_REPORT_QUERY = "";
    // 体检接口调用路径 - 打印模板配置
    String API_DICT_REPORT_ITEM = "";
    // 体检接口调用路径 - 打回分科/初审
    String API_INITIAL_INSPECTION_REJECT = "";
    // 体检接口调用路径 - 取消初检
    String API_INITIAL_INSPECTION_CANCEL = "";
    // 体检接口调用路径 - 取消终审
    String API_FINAL_INSPECTION_CANCEL = "";
    // 体检接口调用路径 - 问卷字典
    String API_DICT_QUESTION = "";
    // 体检接口调用路径 - 状态同步
    String API_REPORT_STATUS = "";


}
