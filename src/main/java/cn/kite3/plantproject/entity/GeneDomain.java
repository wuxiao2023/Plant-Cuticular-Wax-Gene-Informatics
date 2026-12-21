package cn.kite3.plantproject.entity;

/**
 * <p>
 * blast+hmmer的222个基因对应的结构域信息
 * </p>
 *
 * @author ${author}
 * @since 2022-09-18
 */
public class GeneDomain{

    private Long id;
    /**
     * 基因id
     */
    private Long geneId;
    /**
     * 结构域分类（0代表默认分类，1代表LRR，2代表KD，3代表其他）
     */
    private Integer domainType;
    /**
     * 结构域名称
     */
    private String domain;
    private String domainUrl;
    private String domainTxtUrl;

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

    public Integer getDomainType() {
        return domainType;
    }

    public void setDomainType(Integer domainType) {
        this.domainType = domainType;
    }

    public String getDomain() {
        return domain;
    }

    public void setDomain(String domain) {
        this.domain = domain;
    }

    public String getDomainUrl() {
        return domainUrl;
    }

    public void setDomainUrl(String domainUrl) {
        this.domainUrl = domainUrl;
    }

    public String getDomainTxtUrl() {
		return domainTxtUrl;
	}

	public void setDomainTxtUrl(String domainTxtUrl) {
		this.domainTxtUrl = domainTxtUrl;
	}

    @Override
    public String toString() {
        return "GeneDomain{" +
        ", id=" + id +
        ", geneId=" + geneId +
        ", domainType=" + domainType +
        ", domain=" + domain +
        ", domainUrl=" + domainUrl +
        "}";
    }
}
