package cn.kite3.plantproject.entity;

/**
 * <p>
 * 
 * </p>
 *
 * @author ${author}
 * @since 2022-09-20
 */

public class HmmOut{

    private Long id;
    private Long geneId;
    private Long plantId;
    private String eValue;
    private Long domainId;
    private String domainName;
    private Integer domainType;
    private int isRead;
    private String outUrl1;
    private String outUrl2;


    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getGeneId() {
        return geneId;
    }

    public void setGeneId(Long geneId) {
        this.geneId = geneId;
    }

    public Long getPlantId() {
        return plantId;
    }

    public void setPlantId(Long plantId) {
        this.plantId = plantId;
    }

    public String geteValue() {
        return eValue;
    }

    public void seteValue(String eValue) {
        this.eValue = eValue;
    }

    public Long getDomainId() {
        return domainId;
    }

    public void setDomainId(Long domainId) {
        this.domainId = domainId;
    }

    public String getDomainName() {
        return domainName;
    }

    public void setDomainName(String domainName) {
        this.domainName = domainName;
    }

    public Integer getDomainType() {
        return domainType;
    }

    public void setDomainType(Integer domainType) {
        this.domainType = domainType;
    }

    public int getIsRead() {
		return isRead;
	}

	public void setIsRead(int isRead) {
		this.isRead = isRead;
	}

	public String getOutUrl1() {
        return outUrl1;
    }

    public void setOutUrl1(String outUrl1) {
        this.outUrl1 = outUrl1;
    }

    public String getOutUrl2() {
        return outUrl2;
    }

    public void setOutUrl2(String outUrl2) {
        this.outUrl2 = outUrl2;
    }

    @Override
    public String toString() {
        return "HmmOut{" +
        ", id=" + id +
        ", geneId=" + geneId +
        ", plantId=" + plantId +
        ", eValue=" + eValue +
        ", domainId=" + domainId +
        ", domainName=" + domainName +
        ", domainType=" + domainType +
        ", outUrl1=" + outUrl1 +
        ", outUrl2=" + outUrl2 +
        "}";
    }
}
