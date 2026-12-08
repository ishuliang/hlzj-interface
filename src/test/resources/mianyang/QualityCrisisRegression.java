import java.nio.file.Path;
import java.sql.*;
import javax.xml.parsers.DocumentBuilderFactory;

/** 单独运行的实际 SQL 回归：使用 Java 21 与 H2 jar，仅连接内存库。 */
class QualityCrisisRegression {
    static int passed;
    static int failed;
    public static void main(String[] args) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        var document = factory.newDocumentBuilder().parse(Path.of(args[0]).toFile());
        var sql = document.getElementsByTagName("select").item(0).getTextContent().replace("#{idPatient}", "?");
        try (var db = DriverManager.getConnection("jdbc:h2:mem:quality;MODE=MSSQLServer")) {
            var s = db.createStatement();
            s.execute("create table VocaQualityCheckDetail (ID_CheckDetail int primary key, ID_Patient int, ID_PatientExamItem int, ID_Warning int, AbnormalType varchar, ExamItemResultsText varchar, ID_Depart int, OperateName varchar, OperateTime varchar)");
            s.execute("create table VocaPatientAbnormalWarning (ID_Warning int primary key, ID_Patient int, ID_PatientExamItem int, ReportWarning int, FollowState varchar, SourceDeptName varchar, QualityNote varchar, PlanFollowTime varchar, NoticeWarningId int, ParentWarningId int, AbnormalType varchar, AbnormalWarning varchar, ExamItemName varchar, OperateName varchar, OperateTime varchar)");
            s.execute("create table VocaPatientExamItem (ID_PatientExamItem int primary key, ID_Patient int, ExamItemName varchar, ReportWarning int, ID_Depart int)");
            s.execute("insert into VocaQualityCheckDetail (ID_CheckDetail,ID_Patient,ID_PatientExamItem,ID_Warning,AbnormalType,ExamItemResultsText) values (1,99,21,11,'B类','相同结果'),(2,99,22,null,'B类','相同结果')");
            s.execute("insert into VocaPatientExamItem values (21,99,'项目一',1,1),(22,99,'项目二',0,1),(23,100,'手工项目',0,1)");
            s.execute("insert into VocaPatientAbnormalWarning (ID_Warning,ID_Patient,ID_PatientExamItem,FollowState) values (11,99,21,'已通知')");
            s.execute("insert into VocaPatientAbnormalWarning (ID_Warning,ID_Patient,ID_PatientExamItem,ReportWarning,FollowState,NoticeWarningId) values (12,99,21,0,'待随访',11)");
            try (var query = db.prepareStatement(sql)) {
                bind(query,99);
                expect(count(query)==2,"通知与随访不扩行，同文不同质控明细不合并");
                try(var rows=query.executeQuery()) {
                    rows.next();
                    expect(rows.getInt("idCheckDetail")==1 && rows.getInt("idWarning")==11,"保留明细ID与操作ID");
                    expect(rows.getInt("reportWarning")==1,"保留上报状态回填");
                }
                s.execute("update VocaPatientAbnormalWarning set FollowState='删除' where ID_Warning=11");
                expect(count(query)==1,"按已关联异常ID删除后隐藏");
                s.execute("insert into VocaPatientAbnormalWarning (ID_Warning,ID_Patient,ID_PatientExamItem,FollowState) values (13,99,22,'删除')");
                expect(count(query)==0,"P1：无关联异常ID，按检查项删除后隐藏");
                s.execute("insert into VocaPatientAbnormalWarning (ID_Warning,ID_Patient,ID_PatientExamItem,FollowState) values (14,100,23,'待随访')");
                bind(query,100);
                expect(count(query)==1,"P2：未有质控明细的手工新增记录可见");
                s.execute("insert into VocaPatientAbnormalWarning (ID_Warning,ID_Patient,ID_PatientExamItem,FollowState,NoticeWarningId) values (15,100,23,'待随访',14)");
                s.execute("insert into VocaPatientAbnormalWarning (ID_Warning,ID_Patient,ID_PatientExamItem,FollowState,ParentWarningId) values (16,100,23,'待随访',14)");
                expect(count(query)==1,"手工通知对应的随访与后续随访不扩行");
                s.execute("update VocaPatientAbnormalWarning set FollowState='删除' where ID_Warning=14");
                expect(count(query)==0,"手工主记录删除后不由子记录重新补回");
                s.execute("insert into VocaPatientAbnormalWarning (ID_Warning,ID_Patient,ID_PatientExamItem,FollowState) values (17,99,22,'已通知')");
                bind(query,99);
                expect(count(query)==1,"删除后重新新增同一检查项时可见且只出一行");
                try(var rows=query.executeQuery()) { rows.next(); expect(rows.getInt("idWarning")==17,"重新新增后使用最新操作ID"); }
                s.execute("insert into VocaPatientAbnormalWarning (ID_Warning,ID_Patient,ID_PatientExamItem,FollowState) values (18,99,22,'删除')");
                expect(count(query)==0,"最新删除记录不能被旧有效记录覆盖");
                s.execute("insert into VocaPatientAbnormalWarning (ID_Warning,ID_Patient,ID_PatientExamItem,FollowState) values (19,99,21,'已通知')");
                expect(count(query)==1,"已有显式关联的质控明细删除后重新新增通知可见");
                s.execute("insert into VocaQualityCheckDetail (ID_CheckDetail,ID_Patient,ID_PatientExamItem,ID_Warning) values (3,102,31,0)");
                s.execute("insert into VocaPatientAbnormalWarning (ID_Warning,ID_Patient,ID_PatientExamItem,FollowState) values (32,102,31,'删除')");
                bind(query,102);
                expect(count(query)==0,"零值异常ID同样识别检查项删除状态");
                s.execute("insert into VocaPatientAbnormalWarning (ID_Warning,ID_Patient,FollowState) values (33,103,'已通知'),(34,103,'已通知')");
                bind(query,103);
                expect(count(query)==2,"没有检查项ID的不同通知主记录不误合并");
                bind(query,101);
                expect(count(query)==0,"患者隔离");
            }
        }
        System.out.println("passed="+passed+", failed="+failed);
        if(failed!=0) throw new AssertionError("SQL回归未通过");
    }
    static void bind(PreparedStatement q,int id) throws Exception {
        for(int i=1;i<=q.getParameterMetaData().getParameterCount();i++) q.setInt(i,id);
    }
    static int count(PreparedStatement q) throws Exception {
        int n=0; try(var rows=q.executeQuery()) { while(rows.next()) n++; } return n;
    }
    static void expect(boolean ok,String name) {
        System.out.println((ok?"PASS ":"FAIL ")+name); if(ok)passed++; else failed++;
    }
}
