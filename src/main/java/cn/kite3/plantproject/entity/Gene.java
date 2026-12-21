package cn.kite3.plantproject.entity;

/**
 * <p>
 * blast+hmmer的222个基因信息
 * </p>
 *
 * @author ${author}
 * @since 2022-09-18
 */
public class Gene{

    private Long id;
    /**
     * 基因名称
     */
    private String name;
    /**
     * 基因id
     */
    private String geneId;
    /**
     * 蛋白质id
     */
    private String proteinId;
    /**
     * 序列地址
     */
    private String sequenceUrl;
    /**
     * 0表示或，1表示合
     */
    private Integer relation;
    /**
     * ","集合，0代表默认分类，1代表LRR，2代表KD，3代表其他
     */
    private String domainTypes;
    private Integer sort;


    public void setData(Long id,String name,String geneId,String proteinId,String sequenceUrl,Integer relation,String domainTypes,Integer sort) {
        this.id = id;
        this.name = name;
        this.geneId = geneId;
        this.proteinId = proteinId;
        this.sequenceUrl = sequenceUrl;
        this.relation = relation;
        this.domainTypes = domainTypes;
        this.sort = sort;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getGeneId() {
        return geneId;
    }

    public void setGeneId(String geneId) {
        this.geneId = geneId;
    }

    public String getProteinId() {
        return proteinId;
    }

    public void setProteinId(String proteinId) {
        this.proteinId = proteinId;
    }

    public String getSequenceUrl() {
		return sequenceUrl;
	}

	public void setSequenceUrl(String sequenceUrl) {
		this.sequenceUrl = sequenceUrl;
	}

	public Integer getRelation() {
        return relation;
    }

    public void setRelation(Integer relation) {
        this.relation = relation;
    }

    public String getDomainTypes() {
        return domainTypes;
    }

    public void setDomainTypes(String domainTypes) {
        this.domainTypes = domainTypes;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

    @Override
    public String toString() {
        return "Gene{" +
        ", id=" + id +
        ", name=" + name +
        ", geneId=" + geneId +
        ", proteinId=" + proteinId +
        ", relation=" + relation +
        ", domainTypes=" + domainTypes +
        ", sort=" + sort +
        "}";
    }
}
