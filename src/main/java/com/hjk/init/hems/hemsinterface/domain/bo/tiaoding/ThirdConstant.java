package com.hjk.init.hems.hemsinterface.domain.bo.tiaoding;

/**
 * @author zlp
 * @description 三方体软常量
 * @since 2026/3/6
 */
public interface ThirdConstant {

    // 体检接口调用路径 - 用户字典查询
    String API_QUERY_USERS = "";
    // 体检接口调用路径 - 结论字典查询
    String API_DICT_CONCLUSION = "";
    // 体检接口调用路径 - 危急值查询
    String API_DANGER_VALUE = "";
    // 体检接口调用路径 - 查询体检号
    String API_PATIENT_EXAM_BY_ID = "/api/public/open/json/patientexam_id";
    // 体检接口调用路径 - 体检状态查询
    String API_PATIENT_STATUS = "";
    // 体检接口调用路径 - 体检人数据查询
    String API_PATIENT_EXAM_RESULT_QUERY = "/api/public/open/json/patientexam_resultquery";
    // 体检接口调用路径 - 推送主检结论
    String API_SYNC_GENERAL_CONCLUSIONS = "/api/public/open/json/sync_generalConclusions";
    // 体检接口调用路径 - 主检结论查询
    String API_REPORT_QUERY = "";
    // 体检接口调用路径 -
    String API_DICT_REPORT_ITEM = "";
    // 体检接口调用路径 - 打回分科
    String API_INITIAL_INSPECTION_REJECT = "/api/public/open/json/open_reportstatus";
    // 体检接口调用路径 - 取消初检
    String API_INITIAL_INSPECTION_CANCEL = "/api/public/open/json/open_reportstatus";
    // 体检接口调用路径 - 取消总审
    String API_FINAL_INSPECTION_CANCEL = "/api/public/open/json/open_reportstatus";
    // 体检接口调用路径 - 问卷字典
    String API_DICT_QUESTION = "";
    // 体检接口调用路径 - 状态同步
    String API_REPORT_STATUS = "/api/public/open/json/open_reportstatus";


}
