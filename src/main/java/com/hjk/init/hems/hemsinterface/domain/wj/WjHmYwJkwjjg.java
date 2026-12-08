package com.hjk.init.hems.hemsinterface.domain.wj;

import javax.persistence.Column;
import javax.persistence.Table;
import java.io.Serializable;
import java.util.Objects;

@Table(name = "VW_HM_YW_JKWJJG")
public class WjHmYwJkwjjg implements Serializable {
    @Column(name = "TJH000")
    private String tjh000;

    @Column(name = "WJDM00")
    private String wjdm00;

    @Column(name = "WJJG00")
    private String wjjg00;

    @Column(name = "LB0000")
    private String lb0000;

    @Column(name = "LBMC00")
    private String lbmc00;

    @Column(name = "WJXM00")
    private String wjxm00;

    @Column(name = "PYSM00")
    private String pysm00;

    @Column(name = "XSXH00")
    private String xsxh00;

    @Column(name = "BGXS00")
    private String bgxs00;

    @Column(name = "ZDXM00")
    private String zdxm00;

    @Column(name = "WJXMID")
    private String wjxmid;

    @Column(name = "KYZDMC")
    private String kyzdmc;

    @Column(name = "SYXB00")
    private String syxb00;

    @Column(name = "FS0000")
    private String fs0000;

    @Column(name = "JLMC00")
    private String jlmc00;

    /**
     * @return TJH000
     */
    public String getTjh000() {
        return tjh000;
    }

    /**
     * @param tjh000
     */
    public void setTjh000(String tjh000) {
        this.tjh000 = tjh000;
    }

    /**
     * @return WJDM00
     */
    public String getWjdm00() {
        return wjdm00;
    }

    /**
     * @param wjdm00
     */
    public void setWjdm00(String wjdm00) {
        this.wjdm00 = wjdm00;
    }

    /**
     * @return WJJG00
     */
    public String getWjjg00() {
        return wjjg00;
    }

    /**
     * @param wjjg00
     */
    public void setWjjg00(String wjjg00) {
        this.wjjg00 = wjjg00;
    }

    /**
     * @return LB0000
     */
    public String getLb0000() {
        return lb0000;
    }

    /**
     * @param lb0000
     */
    public void setLb0000(String lb0000) {
        this.lb0000 = lb0000;
    }

    /**
     * @return LBMC00
     */
    public String getLbmc00() {
        return lbmc00;
    }

    /**
     * @param lbmc00
     */
    public void setLbmc00(String lbmc00) {
        this.lbmc00 = lbmc00;
    }

    /**
     * @return WJXM00
     */
    public String getWjxm00() {
        return wjxm00;
    }

    /**
     * @param wjxm00
     */
    public void setWjxm00(String wjxm00) {
        this.wjxm00 = wjxm00;
    }

    /**
     * @return PYSM00
     */
    public String getPysm00() {
        return pysm00;
    }

    /**
     * @param pysm00
     */
    public void setPysm00(String pysm00) {
        this.pysm00 = pysm00;
    }

    /**
     * @return XSXH00
     */
    public String getXsxh00() {
        return xsxh00;
    }

    /**
     * @param xsxh00
     */
    public void setXsxh00(String xsxh00) {
        this.xsxh00 = xsxh00;
    }

    /**
     * @return BGXS00
     */
    public String getBgxs00() {
        return bgxs00;
    }

    /**
     * @param bgxs00
     */
    public void setBgxs00(String bgxs00) {
        this.bgxs00 = bgxs00;
    }

    /**
     * @return ZDXM00
     */
    public String getZdxm00() {
        return zdxm00;
    }

    /**
     * @param zdxm00
     */
    public void setZdxm00(String zdxm00) {
        this.zdxm00 = zdxm00;
    }

    /**
     * @return WJXMID
     */
    public String getWjxmid() {
        return wjxmid;
    }

    /**
     * @param wjxmid
     */
    public void setWjxmid(String wjxmid) {
        this.wjxmid = wjxmid;
    }

    /**
     * @return KYZDMC
     */
    public String getKyzdmc() {
        return kyzdmc;
    }

    /**
     * @param kyzdmc
     */
    public void setKyzdmc(String kyzdmc) {
        this.kyzdmc = kyzdmc;
    }

    /**
     * @return SYXB00
     */
    public String getSyxb00() {
        return syxb00;
    }

    /**
     * @param syxb00
     */
    public void setSyxb00(String syxb00) {
        this.syxb00 = syxb00;
    }

    /**
     * @return FS0000
     */
    public String getFs0000() {
        return fs0000;
    }

    /**
     * @param fs0000
     */
    public void setFs0000(String fs0000) {
        this.fs0000 = fs0000;
    }

    /**
     * @return JLMC00
     */
    public String getJlmc00() {
        return jlmc00;
    }

    /**
     * @param jlmc00
     */
    public void setJlmc00(String jlmc00) {
        this.jlmc00 = jlmc00;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        WjHmYwJkwjjg that = (WjHmYwJkwjjg) o;

        if (!Objects.equals(tjh000, that.tjh000)) return false;
        if (!Objects.equals(wjjg00, that.wjjg00)) return false;
        return Objects.equals(wjxm00, that.wjxm00);
    }

    @Override
    public int hashCode() {
        int result = tjh000 != null ? tjh000.hashCode() : 0;
        result = 31 * result + (wjjg00 != null ? wjjg00.hashCode() : 0);
        result = 31 * result + (wjxm00 != null ? wjxm00.hashCode() : 0);
        return result;
    }
}