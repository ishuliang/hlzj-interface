package com.hjk.init.hems.hemsinterface.domain.bo.weining;

/**
 * @author zlp
 * @description 三方体软常量
 * @since 2026/3/6
 */
public interface ThirdConstant {

    // 体检接口调用路径 - 用户字典查询
    String API_QUERY_USERS = "/open/dict/user";
    // 科室字典查询
    String API_QUERY_DEPT = "/open/dict/dept";
    // 医院编码字典查询，真实路径待联调确认
    String API_QUERY_HOSPITAL_CODE = "";
    // 体检接口调用路径 - 结论字典查询
    String API_DICT_CONCLUSION = "/open/dict/conclusion";
    // 体检接口调用路径 - 危急值查询
    String API_DANGER_VALUE = "/open/danger/value";
    // 体检接口调用路径 - 查询体检号
    String API_PATIENT_EXAM_BY_ID = "/open/patient/exam/id";
    // 体检接口调用路径 - 体检状态查询
    String API_PATIENT_STATUS = "";
    // 体检接口调用路径 - 体检人数据查询
    String API_PATIENT_EXAM_RESULT_QUERY = "/open/patient/exam/result/query";
    // 体检接口调用路径 - 推送主检结论
    String API_SYNC_GENERAL_CONCLUSIONS = "/open/sync/general/conclusions";
    // 体检接口调用路径 - 主检结论查询
    String API_REPORT_QUERY = "/open/report/query";
    // 体检接口调用路径 -
    String API_DICT_REPORT_ITEM = "";
    // 体检接口调用路径 - 打回分科
    String API_INITIAL_INSPECTION_REJECT = "/open/Initial/inspection/reject";
    // 体检接口调用路径 - 取消初检
    String API_INITIAL_INSPECTION_CANCEL = "/open/Initial/inspection/cancel";
    // 体检接口调用路径 - 取消总审
    String API_FINAL_INSPECTION_CANCEL = "/open/final/inspection/cancel";
    // 体检接口调用路径 - 问卷字典
    String API_DICT_QUESTION = "/open/dict/question";
    // 体检接口调用路径 - 状态同步
    String API_REPORT_STATUS = "/open/report/status";
    // 体检接口调用路径 - 危急值同步/修改
    String API_DANGER_VALUE_SYNC = "/open/danger/value/sync";
    // 体检接口调用路径 - 危急值撤销
    String API_DANGER_VALUE_CANCEL = "/open/danger/value/cancel";
    // 体检接口调用路径 - 危急值查询（接口文档18）
    String API_DANGER_VALUE_QUERY = "/open/danger/value/query";
    // 体检接口调用路径 - 初审通过（接口文档19）
    String API_INITIAL_REVIEW_PASS = "/open/initial/review/pass";


}
