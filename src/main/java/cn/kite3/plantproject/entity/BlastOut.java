package cn.kite3.plantproject.entity;

/**
 * <p>
 * 
 * </p>
 *
 * @author ${author}
 * @since 2022-09-19
 */
public class BlastOut{

    private Long id;
    private Long geneId;
    private Long plantId;
    private String eValue;
    private int isRead;
    private String outUrl6;
    private String outUrl0;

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

    public int getIsRead() {
		return isRead;
	}

	public void setIsRead(int isRead) {
		this.isRead = isRead;
	}

	public String getOutUrl6() {
        return outUrl6;
    }

    public void setOutUrl6(String outUrl6) {
        this.outUrl6 = outUrl6;
    }

    public String getOutUrl0() {
        return outUrl0;
    }

    public void setOutUrl0(String outUrl0) {
        this.outUrl0 = outUrl0;
    }

    @Override
    public String toString() {
        return "BlastOut{" +
        ", id=" + id +
        ", geneId=" + geneId +
        ", plantId=" + plantId +
        ", eValue=" + eValue +
        ", outUrl6=" + outUrl6 +
        ", outUrl0=" + outUrl0 +
        "}";
    }
}
