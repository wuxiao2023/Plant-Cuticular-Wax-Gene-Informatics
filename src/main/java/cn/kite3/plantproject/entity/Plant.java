package cn.kite3.plantproject.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * <p>
 * blast+hmmer的416个物种信息
 * </p>
 *
 * @author ${author}
 * @since 2022-09-18
 */
public class Plant {

    private static final long serialVersionUID = 1L;

    private Long id;
    /**
     * 拉丁文
     */
    private String scientificName;
    /**
     * 通用名
     */
    private String commonName;
    /**
     * 序列地址
     */
    private String sequenceUrl;
    /**
     * 描述
     */
    private String decs;
    /**
     * 添加时间
     */
    private Date createTime;


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getScientificName() {
        return scientificName;
    }

    public void setScientificName(String scientificName) {
        this.scientificName = scientificName;
    }

    public String getCommonName() {
        return commonName;
    }

    public void setCommonName(String commonName) {
        this.commonName = commonName;
    }

    public String getSequenceUrl() {
        return sequenceUrl;
    }

    public void setSequenceUrl(String sequenceUrl) {
        this.sequenceUrl = sequenceUrl;
    }

    public String getDecs() {
        return decs;
    }

    public void setDecs(String decs) {
        this.decs = decs;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    protected Serializable pkVal() {
        return this.id;
    }

    @Override
    public String toString() {
        return "Plant{" +
        ", id=" + id +
        ", scientificName=" + scientificName +
        ", commonName=" + commonName +
        ", sequenceUrl=" + sequenceUrl +
        ", decs=" + decs +
        ", createTime=" + createTime +
        "}";
    }
}
