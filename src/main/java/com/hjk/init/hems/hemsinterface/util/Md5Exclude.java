package com.hjk.init.hems.hemsinterface.util;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 分科数据MD5排除注解。
 *
 * <p>标注在字段上表示该字段不参与分科数据MD5计算（即不属于需要写入 Voca 业务表的业务数据，
 * 通常为来源于 DictXXX 字典/展示类字段，如科室/收费项/检查项名称、类型、排序、状态、备注、
 * 价格、医生签名等）。</p>
 *
 * <p>语义：默认所有非静态字段均参与MD5，被本注解标注的字段被排除；
 * 新增字段如来源于字典/仅用于展示，必须同步标注本注解。</p>
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Md5Exclude {
}
